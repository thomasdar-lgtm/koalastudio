package com.koala.studio

/** Ce qui est déjà connu au premier lancement : les trois premiers épisodes et la liste d'idées. */
object Depart {
    data class Connu(val titre: String, val description: String, val vignetteMs: Long)

    val episodes = mapOf(
        1 to Connu(
            "Les bergers sur échasses",
            "Dans les Landes, les bergers surveillaient leurs moutons… sur des échasses. Et un boulanger d'Arcachon est allé de Paris à Moscou avec ! Tu tiendrais combien de mètres ?\n#lesaviezvous #histoire #landes #apprendresurtiktok",
            17_000,
        ),
        2 to Connu(
            "Les jeux Atari enterrés",
            "En 1983, Atari enterre des cartouches de jeu dans le désert. Pendant trente ans, beaucoup croient à une légende… Et toi, c'est quoi le pire jeu auquel tu as joué ?\n#lesaviezvous #jeuxvideo #retrogaming #apprendresurtiktok",
            4_000,
        ),
        3 to Connu(
            "La brique de lait",
            "Ta brique de lait n'a jamais été vide 🥛 Elle est fabriquée, remplie et soudée en même temps, à travers le lait. Retourne la tienne : tu vois les triangles ? (Certaines marques utilisent un autre procédé, avec des cartons prédécoupés remplis par le haut.)\n#lesaviezvous #commentcamarche #apprendresurtiktok #lait #usine",
            69_950,
        ),
    )

    val idees = listOf(
        Idee("i1", "Les étiquettes de prix", "Comment elles changent toutes seules", EtatIdee.A_FAIRE),
        Idee("i2", "Le train et le signal rouge", "Il le déclenche avec les rails", EtatIdee.A_FAIRE),
        Idee("i3", "Micro-ondes", "", EtatIdee.ECARTEE),
        Idee("i4", "Climatisation", "", EtatIdee.ECARTEE),
        Idee("i5", "Fermeture éclair", "", EtatIdee.ECARTEE),
        Idee("i6", "Pistolet à essence", "", EtatIdee.ECARTEE),
        Idee("i7", "Ceinture de sécurité", "", EtatIdee.ECARTEE),
        Idee("i8", "Monnayeur", "", EtatIdee.ECARTEE),
    )
}
