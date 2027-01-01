package com.example.data

data class ArmorSkillEntry(
  val id: String,
  val name: String,
  val points: String,
  val effect: String,
  val decorations: String,
)

object Mhp3rdDatabaseExtras {

  val monsterMaterials: Map<String, List<String>> = mapOf(
    "zinogre" to listOf("Cuerno Zinogre", "Garra Zinogre", "Placa Zinogre", "Jaspe Zinogre (RA)", "Bicho fulgor", "Cola Zinogre"),
    "nargacuga" to listOf("Colmillo Nargacuga", "Piel Nargacuga", "Ala filo", "Médula Nargacuga", "Cola púa"),
    "rathalos" to listOf("Escama Rathalos", "Placa Rathalos", "Rubí Rathalos (RA)", "Garra ala", "Cola Rathalos"),
    "rathian" to listOf("Escama Rathian", "Placa Rathian", "Rubí Rathian (RA)", "Púa Rathian", "Bolsa fuego"),
    "tigrex" to listOf("Colmillo Tigrex", "Garra Tigrex", "Cráneo Tigrex", "Quijada Tigrex", "Cola Tigrex"),
    "barioth" to listOf("Colmillo ámbar", "Escama Barioth", "Púa ala", "Bolsa congel.", "Cola Barioth"),
    "diablos" to listOf("Cuerno retorcido", "Cuerno majestuoso (RA)", "Caparazón Diablos", "Médula Diablos", "Cola Diablos"),
    "deviljho" to listOf("Colmillo Deviljho", "Garra Deviljho", "Gema Deviljho (RA)", "Cuero cabelludo", "Cola Deviljho"),
    "amatsu" to listOf("Cuerno Amatsu", "Garra Amatsu", "Membrana Amatsu", "Gema celestial (RA)", "Cola Amatsu"),
    "jhen_mohran" to listOf("Colmillo Jhen", "Caparazón robusto", "Gema Tierra (RA)", "Brazal Jhen", "Mineral raro"),
    "royal_ludroth" to listOf("Esponja real", "Cresta Ludroth", "Garra Ludroth", "Bolsa torrente", "Cola Ludroth"),
    "agnaktor" to listOf("Pico Agnaktor", "Garra Agnaktor", "Aleta dorsal", "Piedra magma", "Cola Agnaktor"),
  )

  val guildKeyQuests: List<KeyQuestEntry> = listOf(
    KeyQuestEntry("g3_1", "Gremio 3★", "Barroth el demoledor", "Cazar 1 Barroth", "Llanos Arenosos"),
    KeyQuestEntry("g3_2", "Gremio 3★", "Reino en el bosque", "Cazar 1 Ludroth Real", "Bosque Inundado"),
    KeyQuestEntry("g3_3", "Gremio 3★", "El canto del caos", "Cazar 1 Qurupeco", "Isla Desierta"),
    KeyQuestEntry("g3_u", "Gremio 3★", "La reina carmesí", "Cazar 1 Rathian", "Picos Nebulosos", isUrgent = true),
    KeyQuestEntry("g4_1", "Gremio 4★", "Sombra blanca", "Cazar 1 Gigginox", "Tundra"),
    KeyQuestEntry("g4_2", "Gremio 4★", "Tormenta en los picos", "Cazar 1 Nargacuga", "Picos Nebulosos"),
    KeyQuestEntry("g4_3", "Gremio 4★", "Martillo de lava", "Cazar 1 Uragaan", "Volcán"),
    KeyQuestEntry("g4_u", "Gremio 4★", "Furia de trueno", "Cazar 1 Zinogre", "Picos Nebulosos", isUrgent = true),
    KeyQuestEntry("g5_u", "Gremio 5★", "Arena y colmillos", "Repeler a Jhen Mohran", "Gran Desierto", isUrgent = true),
    KeyQuestEntry("g6_1", "Rango Alto 6★", "Garras de sombra", "Cazar 1 Nargacuga (RA)", "Bosque Inundado"),
    KeyQuestEntry("g6_2", "Rango Alto 6★", "Colmillos del viento", "Cazar 1 Barioth (RA)", "Tundra"),
    KeyQuestEntry("g6_3", "Rango Alto 6★", "Rey de la ceniza", "Cazar 1 Rathalos (RA)", "Volcán"),
    KeyQuestEntry("g6_u", "Rango Alto 6★", "Señor del relámpago", "Cazar 1 Zinogre (RA)", "Picos Nebulosos", isUrgent = true),
    KeyQuestEntry("g7_1", "Rango Alto 7★", "Rival del desierto", "Cazar 1 Diablos (RA)", "Llanos Arenosos"),
    KeyQuestEntry("g7_2", "Rango Alto 7★", "Bestia de acero", "Cazar 1 Tigrex (RA)", "Tundra"),
    KeyQuestEntry("g7_3", "Rango Alto 7★", "Serpiente de fuego", "Cazar 1 Agnaktor (RA)", "Volcán"),
    KeyQuestEntry("g7_4", "Rango Alto 7★", "El devorador errante", "Cazar 1 Deviljho (RA)", "Volcán"),
    KeyQuestEntry("g8_u1", "Rango Alto 8★", "Tempestad divina", "Abatir a Amatsu", "Picos Sagrados", isUrgent = true),
    KeyQuestEntry("g8_u2", "Rango Alto 8★", "Dios de la destrucción", "Abatir a Alatreon", "Tierra Sagrada", isUrgent = true),
    KeyQuestEntry("g8_u3", "Rango Alto 8★", "El coloso de fuego", "Abatir a Akantor", "Volcán", isUrgent = true),
    KeyQuestEntry("g8_u4", "Rango Alto 8★", "El coloso de hielo", "Abatir a Ukanlos", "Tundra", isUrgent = true),
  )

  val armorSkills: List<ArmorSkillEntry> = listOf(
    ArmorSkillEntry("sk_atk", "Ataque +", "+10 / +15 / +20", "Aumenta el ataque físico (+10, +15 o +20).", "Joya Ataque 1 (+1) · 2 (+3) · 3 (+5)"),
    ArmorSkillEntry("sk_sharp", "Afilado +1 (Artesano)", "+10", "Sube el nivel de filo del arma cuerpo a cuerpo.", "Joya Artesano 1 (+1) · 3 (+2)"),
    ArmorSkillEntry("sk_razor", "Cuchilla afilada (Filo)", "+10", "Reduce a la mitad el desgaste del filo al golpear.", "Joya Filo 1 (+1) · 3 (+4)"),
    ArmorSkillEntry("sk_crit", "Ojo crítico", "+10 / +15 / +20", "Aumenta la afinidad (+10%, +20% o +30%).", "Joya Experto 1 (+1) · 2 (+3) · 3 (+5)"),
    ArmorSkillEntry("sk_wex", "Explorar debilidades", "+10", "Otorga +50% afinidad al golpear zonas débiles.", "Joya Ablandar 1 (+1) · 3 (+4)"),
    ArmorSkillEntry("sk_focus", "Concentración (Carga)", "+10", "Acelera cargas de Gran Espada, Martillo y Arco.", "Joya Carga 1 (+1) · 3 (+4)"),
    ArmorSkillEntry("sk_evade", "Evasión", "+10 / +15", "Amplía los fotogramas de invencibilidad al rodar.", "Joya Evasión 1 (+1) · 2 (+3)"),
    ArmorSkillEntry("sk_evdist", "Dist. evasión", "+10", "Aumenta la distancia de esquiva.", "Joya Salto 1 (+1) · 2 (+3)"),
    ArmorSkillEntry("sk_ear", "Tapones oídos", "+10 / +15", "Bloquea rugidos pequeños (+10) o todos (+15).", "Joya Tapón 1 (+1) · 3 (+4)"),
    ArmorSkillEntry("sk_guard", "Guardia +", "+10 / +15", "Reduce retroceso y desgaste al bloquear con escudo.", "Joya Guardia 1 (+1) · 2 (+3)"),
    ArmorSkillEntry("sk_quick", "Afilado rápido", "+10", "Afila tu arma con solo un movimiento.", "Joya Afilar 1 (+2)"),
    ArmorSkillEntry("sk_ko", "Rey del KO", "+10", "Multiplica x1.1 el daño de aturdimiento en la cabeza.", "Joya KO 1 (+1) · 2 (+3)"),
    ArmorSkillEntry("sk_cap", "Captura experta", "+10", "El icono del monstruo parpadea cuando puede capturarse.", "Joya Percepción 1 (+2)"),
    ArmorSkillEntry("sk_bomb", "Bombardero", "+10", "Aumenta el daño de bombas y combos de explosivos.", "Joya Bomba 1 (+2)"),
  )
}
