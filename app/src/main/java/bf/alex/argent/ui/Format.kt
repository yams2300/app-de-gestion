package bf.alex.argent.ui

/**
 * Le franc CFA ne se divise pas : pas de decimales, pas de virgule,
 * et des groupes de trois chiffres separes par une espace insecable.
 */
fun formaterFcfa(montant: Long, avecUnite: Boolean = true): String {
    val signe = if (montant < 0) "-" else ""
    val chiffres = kotlin.math.abs(montant).toString()
    val groupes = StringBuilder()
    chiffres.reversed().forEachIndexed { index, caractere ->
        if (index > 0 && index % 3 == 0) groupes.append(' ')
        groupes.append(caractere)
    }
    val corps = signe + groupes.reverse().toString()
    return if (avecUnite) "$corps F" else corps
}

fun formaterPourcent(part: Float): String = "${(part * 100).toInt()} %"

/** Phrase lisible pour la regle d'alimentation d'une enveloppe reservee. */
fun decrireRegle(
    regle: bf.alex.argent.data.RegleAlimentation,
    valeur: Long
): String = when (regle) {
    bf.alex.argent.data.RegleAlimentation.POURCENTAGE ->
        if (valeur > 0) "$valeur % de chaque rentree" else "Pourcentage a definir"
    bf.alex.argent.data.RegleAlimentation.MONTANT_FIXE ->
        if (valeur > 0) "${formaterFcfa(valeur)} a chaque rentree" else "Montant a definir"
    bf.alex.argent.data.RegleAlimentation.MANUELLE -> "Montant saisi a chaque rentree"
}
