package com.critter.prototype

import kotlin.random.Random

// The bodies the critter can wear in the main look (from 0.26): the dog, cat and fox from before
// ("Classic", drawn by DogDrawing.kt), and the 31 forms from the "Looks and Behavior Hunt" canvas, drawn
// with the Pen (Forms*.kt). All are stand-ins until the art direction is settled. The talking face is the
// simple face whatever the body. No Android code in here.

enum class FormGroup(val label: String) {
    Classic("Classic"),
    Abstract("Abstract"),
    Animal("Animals"),
    Imaginary("Imaginary"),
}

/**
 * One body. [ground] is the colour of its own background, used for the home screen's text when that's on.
 * [temper] is how it tends to behave (Roam.kt). The canvas letter is in [canvas], for matching them up.
 */
enum class Form(val id: String, val label: String, val group: FormGroup, val ground: Int, val temper: Temperament, val canvas: String) {
    Classic("classic", "Dog, cat or fox", FormGroup.Classic, 0, Temperament(1f, 0.8f, 1f, 0.9f, 0.9f, 1f), ""),
    InkLine("ink", "Ink", FormGroup.Abstract, rgb(0xE8E3D8), Temperament(1.2f, 0.5f, 0.6f, 1f, 0.6f, 0.85f), "A"),
    Swarm("swarm", "Swarm", FormGroup.Abstract, rgb(0x0A0C11), Temperament(1f, 0.9f, 1.1f, 0.8f, 0.8f, 1f), "B"),
    Mercury("mercury", "Mercury", FormGroup.Abstract, rgb(0x000000), Temperament(1.3f, 0.7f, 0.8f, 0.9f, 1f, 0.9f), "C"),
    Kinetic("kinetic", "Kinetic", FormGroup.Abstract, rgb(0xE7E5E0), Temperament(1f, 0.8f, 1f, 0.8f, 0.9f, 1.2f), "D"),
    Shadow("shadow", "Shadow", FormGroup.Abstract, rgb(0x17181B), Temperament(0.9f, 0.3f, 0.5f, 1f, 0.35f, 0.95f), "E"),
    Contour("contour", "Contour", FormGroup.Abstract, rgb(0x0D1311), Temperament(1.1f, 0.6f, 0.7f, 1.1f, 0.7f, 0.8f), "F"),
    Koi("koi", "Koi", FormGroup.Animal, rgb(0x0B1C21), Temperament(1f, 0.8f, 0.6f, 0.9f, 0.7f, 0.8f), "G"),
    Moth("moth", "Moth", FormGroup.Animal, rgb(0x1B191E), Temperament(1.3f, 1f, 0.9f, 0.8f, 0.8f, 1.05f), "H"),
    Raven("raven", "Raven", FormGroup.Animal, rgb(0xD8D7D2), Temperament(1.4f, 0.6f, 0.8f, 0.7f, 1f, 1.1f), "I"),
    Jellyfish("jellyfish", "Jellyfish", FormGroup.Animal, rgb(0x040A16), Temperament(0.8f, 0.6f, 0.5f, 1.3f, 0.6f, 0.6f), "J"),
    Scarab("scarab", "Scarab", FormGroup.Animal, rgb(0x121313), Temperament(1.2f, 0.5f, 0.7f, 0.8f, 0.9f, 1.15f), "K"),
    Owl("owl", "Owl", FormGroup.Animal, rgb(0x161A21), Temperament(1f, 0.6f, 0.5f, 1.2f, 0.9f, 0.9f), "O"),
    Manta("manta", "Manta ray", FormGroup.Animal, rgb(0x062230), Temperament(0.9f, 0.7f, 0.8f, 0.9f, 0.8f, 0.8f), "P"),
    Octopus("octopus", "Octopus", FormGroup.Animal, rgb(0x10191B), Temperament(1.4f, 0.6f, 1f, 0.9f, 0.6f, 0.85f), "Q"),
    Chameleon("chameleon", "Chameleon", FormGroup.Animal, rgb(0xE2E0D8), Temperament(1.3f, 0.5f, 0.5f, 1f, 0.7f, 0.55f), "R"),
    Hummingbird("hummingbird", "Hummingbird", FormGroup.Animal, rgb(0x121419), Temperament(1.3f, 0.8f, 1.1f, 0.6f, 0.9f, 1.5f), "S"),
    Wolf("wolf", "Wolf", FormGroup.Animal, rgb(0x141820), Temperament(1f, 0.7f, 0.8f, 1f, 1f, 1.05f), "T"),
    Tortoise("tortoise", "Tortoise", FormGroup.Animal, rgb(0xCFC6B4), Temperament(0.9f, 0.7f, 0.4f, 1.4f, 0.5f, 0.35f), "W"),
    SnowLeopard("snow_leopard", "Snow leopard", FormGroup.Animal, rgb(0xE7EAED), Temperament(1.1f, 0.5f, 0.9f, 1.1f, 0.9f, 1f), "X"),
    Seahorse("seahorse", "Seahorse", FormGroup.Animal, rgb(0x0C2631), Temperament(0.9f, 0.7f, 0.6f, 1.1f, 0.6f, 0.45f), "Y"),
    Axolotl("axolotl", "Axolotl", FormGroup.Animal, rgb(0x1D2226), Temperament(1f, 0.8f, 0.8f, 1.1f, 0.7f, 0.7f), "Z"),
    Fireflies("fireflies", "Firefly swarm", FormGroup.Animal, rgb(0x0D130F), Temperament(1f, 0.8f, 1f, 0.9f, 0.8f, 0.8f), "AA"),
    Dragon("dragon", "Dragon", FormGroup.Imaginary, rgb(0x1F0D0D), Temperament(1f, 0.6f, 0.6f, 1f, 1f, 0.85f), "L"),
    Kitsune("kitsune", "Kitsune", FormGroup.Imaginary, rgb(0x0D0F1E), Temperament(1f, 0.9f, 1.2f, 0.8f, 0.8f, 1.1f), "M"),
    Abyss("abyss", "Abyss", FormGroup.Imaginary, rgb(0x010305), Temperament(0.9f, 0.35f, 0.4f, 1.1f, 0.4f, 0.75f), "N"),
    Phoenix("phoenix", "Phoenix", FormGroup.Imaginary, rgb(0x130A08), Temperament(1f, 0.8f, 1f, 1f, 1f, 1f), "U"),
    Golem("golem", "Stone golem", FormGroup.Imaginary, rgb(0x1C1C1A), Temperament(0.9f, 0.6f, 0.5f, 1.1f, 1f, 0.65f), "V"),
    Griffin("griffin", "Griffin", FormGroup.Imaginary, rgb(0xE4DCC8), Temperament(1.1f, 0.6f, 0.7f, 0.9f, 1.1f, 1f), "AB"),
    Wisp("wisp", "Will-o'-the-wisp", FormGroup.Imaginary, rgb(0x0A100F), Temperament(1.2f, 0.5f, 1.1f, 0.8f, 0.5f, 0.95f), "AC"),
    Clockwork("clockwork", "Clockwork beetle", FormGroup.Imaginary, rgb(0x1C1612), Temperament(1.2f, 0.6f, 0.8f, 0.8f, 0.9f, 1.05f), "AD"),
    StormCloud("storm_cloud", "Storm cloud", FormGroup.Imaginary, rgb(0xBCC5CF), Temperament(0.9f, 0.6f, 0.8f, 1f, 0.9f, 0.7f), "AE"),
    ;

    /** True when the home screen's text should be light on this form's own background. */
    val darkGround: Boolean get() = isDark(ground)

    companion object {
        /** The dog, cat or fox unless another form was picked. */
        fun byId(id: String?): Form = entries.firstOrNull { it.id == id } ?: Classic
    }
}

/** A fresh drawing for [form] (each keeps its own little state: ripples, embers, the koi's water). Null for Classic. */
fun newArt(form: Form, random: Random = Random): FormArt? = when (form) {
    Form.Classic -> null
    Form.InkLine -> InkArt()
    Form.Swarm -> SwarmArt(random)
    Form.Mercury -> MercuryArt()
    Form.Kinetic -> KineticArt()
    Form.Shadow -> ShadowArt(random)
    Form.Contour -> ContourArt()
    Form.Koi -> KoiArt()
    Form.Moth -> MothArt(random)
    Form.Raven -> RavenArt()
    Form.Jellyfish -> JellyfishArt()
    Form.Scarab -> ScarabArt()
    Form.Owl -> OwlArt()
    Form.Manta -> MantaArt()
    Form.Octopus -> OctopusArt()
    Form.Chameleon -> ChameleonArt(random)
    Form.Hummingbird -> HummingbirdArt()
    Form.Wolf -> WolfArt()
    Form.Tortoise -> TortoiseArt()
    Form.SnowLeopard -> SnowLeopardArt(random)
    Form.Seahorse -> SeahorseArt(random)
    Form.Axolotl -> AxolotlArt()
    Form.Fireflies -> FirefliesArt(random)
    Form.Dragon -> DragonArt()
    Form.Kitsune -> KitsuneArt(random)
    Form.Abyss -> AbyssArt()
    Form.Phoenix -> PhoenixArt(random)
    Form.Golem -> GolemArt(random)
    Form.Griffin -> GriffinArt()
    Form.Wisp -> WispArt(random)
    Form.Clockwork -> ClockworkArt()
    Form.StormCloud -> StormCloudArt(random)
}

/** The engine's state for a still picture of a form (the Looks panel, devcheck): in the middle, facing right. */
fun stillRoamer(x: Float = 195f, y: Float = 300f, seed: Long = 7L): Roamer {
    val s = Roamer(seed)
    s.x = x
    s.y = y
    s.hist.clear()
    for (i in 0 until 60) s.hist.addLast(RoamPt(x - (59 - i) * 2f, y))
    return s
}
