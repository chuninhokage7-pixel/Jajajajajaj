package com.example.data

enum class DatabaseCategory(val label: String) {
  MONSTERS("Monstruos"),
  QUESTS("Misiones"),
  WEAPONS("Armas"),
  SKILLS("Habilidades"),
  ITEMS("Combinaciones"),
}

data class MonsterEntry(
  val id: String,
  val name: String,
  val species: String,
  val element: String,
  val weaknesses: List<String>,
  val weakSpots: String,
  val breakableParts: String,
  val habitats: String,
  val notes: String,
) {
  val materials: List<String> get() = Mhp3rdDatabaseExtras.monsterMaterials[id].orEmpty()
}

data class KeyQuestEntry(
  val id: String,
  val rank: String,
  val title: String,
  val target: String,
  val location: String,
  val isUrgent: Boolean = false,
)

data class WeaponTypeEntry(
  val id: String,
  val name: String,
  val damageType: String,
  val mobility: String,
  val tip: String,
)

data class ComboRecipeEntry(
  val id: String,
  val result: String,
  val ingredientA: String,
  val ingredientB: String,
  val category: String,
  val effect: String,
)

object Mhp3rdDatabase {

  val monsters: List<MonsterEntry> =
    listOf(
      MonsterEntry(
        id = "zinogre",
        name = "Zinogre",
        species = "Wyvern de colmillos",
        element = "Rayo",
        weaknesses = listOf("Hielo", "Agua", "Fuego"),
        weakSpots = "Cabeza y lomo cargado",
        breakableParts = "Cuernos, garras delanteras y cola (cortable)",
        habitats = "Picos Nebulosos",
        notes = "Al cargarse emite rayos azules. Interrumpe su carga atacando la cabeza para evitar su estado furia.",
      ),
      MonsterEntry(
        id = "nargacuga",
        name = "Nargacuga",
        species = "Wyvern volador",
        element = "Ninguno (sangrado/ataques veloces)",
        weaknesses = listOf("Fuego", "Rayo"),
        weakSpots = "Cabeza y cola",
        breakableParts = "Cabeza, alas y cola (cortable)",
        habitats = "Picos Nebulosos, Bosque Inundado",
        notes = "Las bombas sónicas lo aturden cuando se agacha para saltar. Usa evasión hacia sus ataques de cola.",
      ),
      MonsterEntry(
        id = "rathalos",
        name = "Rathalos",
        species = "Wyvern volador",
        element = "Fuego / Veneno",
        weaknesses = listOf("Dragón", "Rayo"),
        weakSpots = "Cabeza y patas",
        breakableParts = "Cabeza, alas y cola (cortable)",
        habitats = "Picos Nebulosos, Volcán, Isla Desierta",
        notes = "Lanza bombas de luz cuando vuele para derribarlo y ganar una ventana de daño segura.",
      ),
      MonsterEntry(
        id = "rathian",
        name = "Rathian",
        species = "Wyvern volador",
        element = "Fuego / Veneno",
        weaknesses = listOf("Dragón", "Rayo"),
        weakSpots = "Cabeza y barriga",
        breakableParts = "Cabeza, alas y cola (cortable)",
        habitats = "Picos Nebulosos, Llanos Arenosos, Bosque Inundado",
        notes = "Corta la cola primero para reducir el alcance de su mortal voltereta venenosa.",
      ),
      MonsterEntry(
        id = "tigrex",
        name = "Tigrex",
        species = "Wyvern volador",
        element = "Ninguno",
        weaknesses = listOf("Rayo", "Dragón"),
        weakSpots = "Cabeza",
        breakableParts = "Cabeza, garras y cola (cortable)",
        habitats = "Tundra, Llanos Arenosos, Volcán",
        notes = "Muy agresivo en sus embestidas. Cuando se canse, aprovechará menos su velocidad y tropieza más.",
      ),
      MonsterEntry(
        id = "barioth",
        name = "Barioth",
        species = "Wyvern volador",
        element = "Hielo",
        weaknesses = listOf("Fuego", "Rayo"),
        weakSpots = "Cabeza y vientre",
        breakableParts = "Colmillos, alas y cola (cortable)",
        habitats = "Tundra",
        notes = "Romper sus alas hace que resbale al aterrizar sobre el hielo, dándote aperturas claras.",
      ),
      MonsterEntry(
        id = "diablos",
        name = "Diablos",
        species = "Wyvern volador",
        element = "Ninguno",
        weaknesses = listOf("Hielo", "Agua", "Dragón"),
        weakSpots = "Vientre y cola",
        breakableParts = "Cuernos (x2) y cola (cortable)",
        habitats = "Llanos Arenosos",
        notes = "Usa bombas sónicas cuando se entierre estando calmado. Si está enojado no surten efecto.",
      ),
      MonsterEntry(
        id = "deviljho",
        name = "Deviljho",
        species = "Wyvern bruto",
        element = "Dragón",
        weaknesses = listOf("Rayo", "Dragón"),
        weakSpots = "Cabeza y pecho (enojado)",
        breakableParts = "Cabeza y cola (cortable)",
        habitats = "Múltiples mapas (invasor)",
        notes = "Lleva carne drogada/envenenada y semillas de nulificación para quitar su estado de defensa baja.",
      ),
      MonsterEntry(
        id = "amatsu",
        name = "Amatsu",
        species = "Dragón anciano",
        element = "Agua / Viento",
        weaknesses = listOf("Dragón", "Fuego"),
        weakSpots = "Cabeza",
        breakableParts = "Cuernos, aletas de pecho y cola",
        habitats = "Picos Sagrados",
        notes = "Cuando prepare el tornado enorme, corre hacia afuera lo antes posible o usa lanzador de balistas.",
      ),
      MonsterEntry(
        id = "jhen_mohran",
        name = "Jhen Mohran",
        species = "Dragón anciano",
        element = "Ninguno",
        weaknesses = listOf("Dragón", "Hielo"),
        weakSpots = "Grietas del lomo y boca",
        breakableParts = "Colmillos, patas y grietas dorsales",
        habitats = "Gran Desierto",
        notes = "Alterna entre cañones, balistas y gong cazador en el barco. Pica su lomo cuando salte junto a la cubierta.",
      ),
      MonsterEntry(
        id = "royal_ludroth",
        name = "Ludroth Real",
        species = "Leviatán",
        element = "Agua",
        weaknesses = listOf("Fuego", "Rayo"),
        weakSpots = "Melena de esponja y cabeza",
        breakableParts = "Cresta, melena y cola (cortable)",
        habitats = "Bosque Inundado, Isla Desierta",
        notes = "El fuego seca rápidamente su melena y lo deja agotado mucho antes.",
      ),
      MonsterEntry(
        id = "agnaktor",
        name = "Agnaktor",
        species = "Leviatán",
        element = "Fuego",
        weaknesses = listOf("Agua", "Hielo"),
        weakSpots = "Pecho y cabeza sin lava endurecida",
        breakableParts = "Pico, garras, aleta dorsal y cola",
        habitats = "Volcán",
        notes = "Las armas de fuego reblandecen su armadura de lava endurecida; en agua haces el mayor daño directo.",
      ),
    )

  val keyQuests: List<KeyQuestEntry> =
    listOf(
      KeyQuestEntry("v2_1", "Aldea 2★", "Arzuros, el devoramiel", "Cazar 1 Arzuros", "Picos Nebulosos"),
      KeyQuestEntry("v2_2", "Aldea 2★", "El rey del desierto", "Cazar 1 Gran Jaggi", "Llanos Arenosos"),
      KeyQuestEntry("v2_3", "Aldea 2★", "Saqueador de la nieve", "Cazar 1 Gran Baggi", "Tundra"),
      KeyQuestEntry("v2_u", "Aldea 2★", "La bestia acorazada", "Cazar 1 Barroth", "Llanos Arenosos", isUrgent = true),
      KeyQuestEntry("v3_1", "Aldea 3★", "Terror del pantano", "Cazar 1 Ludroth Real", "Bosque Inundado"),
      KeyQuestEntry("v3_2", "Aldea 3★", "El glotón del río", "Cazar 1 Qurupeco", "Bosque Inundado"),
      KeyQuestEntry("v3_3", "Aldea 3★", "Veneno en las sombras", "Cazar 1 Gigginox", "Tundra"),
      KeyQuestEntry("v3_u", "Aldea 3★", "La reina de la tierra", "Cazar 1 Rathian", "Picos Nebulosos", isUrgent = true),
      KeyQuestEntry("v4_1", "Aldea 4★", "El dragón de hielo", "Cazar 1 Barioth", "Tundra"),
      KeyQuestEntry("v4_2", "Aldea 4★", "El rey de los cielos", "Cazar 1 Rathalos", "Volcán"),
      KeyQuestEntry("v4_3", "Aldea 4★", "Furia subterránea", "Cazar 1 Uragaan", "Volcán"),
      KeyQuestEntry("v4_u", "Aldea 4★", "El wyvern del trueno", "Cazar 1 Zinogre", "Picos Nebulosos", isUrgent = true),
      KeyQuestEntry("v5_1", "Aldea 5★", "La sombra ágil", "Cazar 1 Nargacuga", "Picos Nebulosos"),
      KeyQuestEntry("v5_2", "Aldea 5★", "El tirano del desierto", "Cazar 1 Diablos", "Llanos Arenosos"),
      KeyQuestEntry("v5_3", "Aldea 5★", "La fiera de magma", "Cazar 1 Agnaktor", "Volcán"),
      KeyQuestEntry("v5_u", "Aldea 5★", "El devorador del desierto", "Repeler/Abatir a Jhen Mohran", "Gran Desierto", isUrgent = true),
    ) + Mhp3rdDatabaseExtras.guildKeyQuests

  val armorSkills: List<ArmorSkillEntry> get() = Mhp3rdDatabaseExtras.armorSkills

  val weaponTypes: List<WeaponTypeEntry> =
    listOf(
      WeaponTypeEntry("gs", "Gran Espada", "Corte", "Lenta", "Concentra tajos cargados nivel 3 en cabezas y colas al derribar al monstruo."),
      WeaponTypeEntry("ls", "Espada Larga", "Corte", "Alta", "Mantén el medidor espiritual en rojo para obtener el mayor incremento de ataque."),
      WeaponTypeEntry("sns", "Espada y Escudo", "Corte / Impacto", "Muy alta", "Puedes usar pociones y bombas sin envainar el arma."),
      WeaponTypeEntry("db", "Espadas Dobles", "Corte", "Muy alta", "Excelente para aplicar daño elemental rápido y estados alterados."),
      WeaponTypeEntry("hm", "Martillo", "Impacto", "Media", "Golpea siempre la cabeza para noquear y abrir ventanas para todo el equipo."),
      WeaponTypeEntry("hh", "Cuerno de Caza", "Impacto", "Media", "Toca melodías de ataque y aguante mientras golpeas la cabeza."),
      WeaponTypeEntry("la", "Lanza", "Corte / Impacto", "Baja (en guardia)", "Domina el contragolpe para no perder ritmo frente a embestidas."),
      WeaponTypeEntry("gl", "Lanza Pistola", "Corte + Fuego", "Baja", "Las explosiones ignoran la dureza del caparazón enemigo."),
      WeaponTypeEntry("sa", "Hacha Espada", "Corte", "Media", "Cambia al modo espada para ataques fluidos que no rebotan."),
      WeaponTypeEntry("lbg", "Ballesta Ligera", "Proyectil", "Muy alta", "Ideal para fuego rápido elemental y soporte con sueño o parálisis."),
      WeaponTypeEntry("hbg", "Ballesta Pesada", "Proyectil", "Lenta", "Maximiza daño continuo con el modo agachado en zonas seguras."),
      WeaponTypeEntry("bow", "Arco", "Proyectil", "Alta", "Mantén la distancia crítica de las flechas para multiplicar tu daño."),
    )

  val comboRecipes: List<ComboRecipeEntry> =
    listOf(
      ComboRecipeEntry("c1", "Poción", "Hierba", "Seta azul", "Curación", "Restaura salud básica."),
      ComboRecipeEntry("c2", "Megapoción", "Poción", "Miel", "Curación", "Restaura gran cantidad de salud."),
      ComboRecipeEntry("c3", "Catalizador", "Bicho amargo", "Miel", "Base", "Necesario para drogas y piel armadura."),
      ComboRecipeEntry("c4", "Medicina ancestral", "Inmunizador", "Cuerno de Kelbi", "Curación", "Cura y maximiza salud y resistencia."),
      ComboRecipeEntry("c5", "Bomba de luz", "Material bomba", "Bicho luminoso", "Caza", "Ciega monstruos y los tira del aire."),
      ComboRecipeEntry("c6", "Bomba sónica", "Material bomba", "Gritador", "Caza", "Aturde a Nargacuga y Diablos bajo tierra."),
      ComboRecipeEntry("c7", "Trampa escollo", "Kit trampa", "Red", "Captura", "Inmoviliza monstruos para daño o captura."),
      ComboRecipeEntry("c8", "Trampa choque", "Kit trampa", "Bicho eléctrico", "Captura", "Trampa rápida ideal para capturar."),
      ComboRecipeEntry("c9", "Bomba tranquilizante", "Material bomba", "Tranquilizante", "Captura", "Úsala (x2) sobre un monstruo débil atrapado."),
      ComboRecipeEntry("c10", "Bebida caliente", "Pimiento picante", "Bicho amargo", "Clima", "Protege del frío en la Tundra."),
      ComboRecipeEntry("c11", "Bebida fría", "Cristal de hielo", "Bicho amargo", "Clima", "Protege del calor en el Volcán y Desierto."),
      ComboRecipeEntry("c12", "Droga demoníaca", "Catalizador", "Semilla poder", "Mejora", "Aumenta el ataque hasta desmayarte."),
    )
}
