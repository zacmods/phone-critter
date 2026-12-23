"""Reads the brain's answers and scores them. Plain Python, no AI libraries, so it can be tested anywhere.

The scoring follows brainGotItRight() in the app's BrainTools.kt: close enough counts.
Names ignore case and punctuation, a text only has to go to the right person, and a search
only has to mention the main word.
"""
import re

CALL_RE = re.compile(r"<start_function_call>call:([A-Za-z_][A-Za-z0-9_]*)\{(.*)\}<end_function_call>", re.S)
ESC = "<escape>"


def parse_fc_object(body):
    """Parses the inside of call:name{...}: key:<escape>text<escape> or key:number, comma separated."""
    args = {}
    i = 0
    while i < len(body):
        colon = body.find(":", i)
        if colon < 0:
            break
        key = body[i:colon].strip().strip(",").strip()
        j = colon + 1
        if body.startswith(ESC, j):
            end = body.find(ESC, j + len(ESC))
            if end < 0:
                raise ValueError("unclosed text value")
            args[key] = body[j + len(ESC):end]
            i = end + len(ESC)
        else:
            end = body.find(",", j)
            raw = body[j:] if end < 0 else body[j:end]
            raw = raw.strip()
            if raw in ("true", "false"):
                value = raw == "true"
            elif raw == "null":
                value = None
            else:
                try:
                    value = int(raw)
                except ValueError:
                    try:
                        value = float(raw)
                    except ValueError:
                        value = raw
            args[key] = value
            i = len(body) if end < 0 else end
        if i < len(body) and body[i] == ",":
            i += 1
    return args


def parse_answer(text):
    """The brain's first action as (name, args), or None if it didn't pick one (or wrote nonsense)."""
    m = CALL_RE.search(text)
    if not m:
        return None
    body = m.group(2)
    # Only the first call counts, like in the app.
    cut = body.find("}<end_function_call>")
    if cut >= 0:
        body = body[:cut]
    try:
        return m.group(1), parse_fc_object(body)
    except ValueError:
        return None


def norm(value):
    return re.sub(r"[^a-z0-9]+", " ", str(value).lower()).strip()


def as_int(value, default=0):
    if value is None:
        return default
    try:
        f = float(value)
    except (TypeError, ValueError):
        return None
    return int(f) if f == int(f) else None


def as_bool(value):
    if isinstance(value, bool):
        return value
    text = str(value).strip().lower()
    if text in ("true", "on", "yes", "1"):
        return True
    if text in ("false", "off", "no", "0"):
        return False
    return None


def got_it_right(got, expected):
    """got: (name, args) or None. expected: {"name", "args"} or None (meaning: no action)."""
    if expected is None:
        return got is None
    if got is None:
        return False
    name, args = got
    if name != expected["name"]:
        return False
    want = expected["args"]
    if name in ("call_contact", "text_contact"):
        return norm(args.get("name", "")) == norm(want["name"])
    if name == "set_timer":
        def total(a):
            h, m, s = as_int(a.get("hours")), as_int(a.get("minutes")), as_int(a.get("seconds"))
            if None in (h, m, s):
                return None
            return h * 3600 + m * 60 + s
        return total(args) is not None and total(args) == total(want)
    if name == "set_alarm":
        return as_int(args.get("hour"), None) == want["hour"] and as_int(args.get("minute")) == want.get("minute", 0)
    if name == "web_search":
        main_word = norm(want["query"]).split(" ")[0]
        return main_word in norm(args.get("query", ""))
    if name == "check_apps":
        return True
    # From 0.23 (brain v3).
    if name == "play_music":
        return norm(want.get("what", "")) in norm(args.get("what", "")) and norm(args.get("app", "")) == norm(want.get("app", ""))
    if name == "media_control":
        return norm(args.get("action", "")) == want["action"]
    if name == "ringer":
        return norm(args.get("mode", "")) == want["mode"]
    if name in ("flashlight", "do_not_disturb"):
        return as_bool(args.get("on")) == want["on"]
    key = {"open_app": "name", "open_settings": "page", "find_photos": "when"}[name]
    return norm(args.get(key, "")) == norm(want[key])


def describe(got):
    if got is None:
        return "no action"
    name, args = got
    return name + "(" + ", ".join(f"{k}={v!r}" for k, v in args.items()) + ")"
