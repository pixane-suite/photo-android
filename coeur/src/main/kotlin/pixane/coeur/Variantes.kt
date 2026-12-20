package pixane.coeur

/** Les modèles de chaque crayon : mêmes calculs, autres réglages. Le premier de chaque famille porte le nom de la famille. */
class Variante(val cle: String, val famille: Brosse, val p: Pointe)

val VARIANTES: List<Variante> = buildList {
    var famille = Brosse.CRAYON
    fun famille(b: Brosse) { famille = b; add(Variante(b.name, b, b.p)) }
    fun modele(nom: String, p: Pointe) = add(Variante("${famille.name}_$nom", famille, p))
    famille(Brosse.CRAYON)
    Brosse.CRAYON.p.run {
        modele("4H", copy(debit = 0.3f, grain = 0.6f, dur = 0.95f, mini = 0.85f, penche = 4f, plafond = 0.55f, taille = 4f))
        modele("2H", copy(debit = 0.4f, grain = 0.65f, dur = 0.9f, mini = 0.8f, penche = 5f, plafond = 0.7f, taille = 4.5f))
        modele("HB", copy(debit = 0.5f, grain = 0.7f, dur = 0.85f, plafond = 0.85f, taille = 5f))
        modele("2B", copy(debit = 0.65f, grain = 0.75f, plafond = 0.95f, taille = 7f))
        modele("4B", copy(debit = 0.75f, grain = 0.8f, mini = 0.6f, dur = 0.65f, plafond = 0.97f, taille = 9f, contraste = 2.8f))
        modele("6B", copy(debit = 0.85f, grain = 0.85f, mini = 0.5f, dur = 0.6f, plafond = 1f, taille = 12f, contraste = 2.5f))
        modele("8B", copy(debit = 0.95f, grain = 0.9f, mini = 0.45f, dur = 0.5f, plafond = 1f, taille = 17f, contraste = 2.2f))
        modele("TECHNIQUE", copy(mini = 0.95f, force = 0.3f, debit = 0.9f, dur = 1f, grain = 0.25f, penche = 0f, taille = 3.5f))
        modele("CROQUIS", copy(mini = 0.35f, force = 0.9f, debit = 0.6f, dur = 0.6f, grain = 0.7f, taille = 11f))
        modele("GRAIN", copy(grain = 1f, contraste = 6f, debit = 0.8f, taille = 13f))
        modele("CIREUX", copy(force = 0.4f, debit = 0.6f, dur = 0.8f, grain = 0.5f, contraste = 1.8f, taille = 11f))
        modele("COULEUR", copy(force = 0.75f, debit = 0.45f, dur = 0.7f, grain = 0.8f, contraste = 2f, plafond = 0.8f, taille = 12f))
        modele("CHARPENTIER", copy(plat = 0.3f, bec = 0f, penche = 0f, debit = 0.6f, grain = 0.8f, taille = 18f))
        modele("VIEUX", copy(force = 0.5f, bruit = 0.5f, grain = 1f, contraste = 3.5f, plafond = 0.7f, taille = 10f))
        modele("MINE", copy(penche = 0f, force = 0.8f, debit = 0.3f, dur = 0.3f, grain = 0.9f, contraste = 2f, taille = 36f))
        modele("OMBRE", copy(penche = 0f, force = 0.85f, debit = 0.12f, dur = 0.05f, grain = 0.7f, contraste = 1.6f, taille = 60f))
        modele("HACHURES", copy(penche = 0f, debit = 0.5f, dur = 0.8f, motif = Motif.HACHURES, maille = 0.17f, taille = 46f))
        modele("CROISEES", copy(penche = 0f, debit = 0.5f, dur = 0.8f, motif = Motif.CROISEES, maille = 0.2f, taille = 46f))
        modele("TOILE", copy(penche = 0f, debit = 0.4f, dur = 0.5f, grain = 0.5f, motif = Motif.TOILE, maille = 0.12f, taille = 60f))
    }
    famille(Brosse.STYLO)
    Brosse.STYLO.p.run {
        modele("01", copy(mini = 1f, taille = 2f))
        modele("03", copy(mini = 1f, taille = 3.5f))
        modele("08", copy(mini = 1f, taille = 8f))
        modele("BILLE", copy(unie = false, force = 0.75f, debit = 0.8f, dur = 0.9f, grain = 0.35f, mini = 0.85f, plafond = 0.92f, taille = 4.5f))
        modele("BILLE_SECHE", copy(unie = false, force = 0.7f, debit = 0.7f, dur = 0.9f, grain = 0.9f, contraste = 4f, mini = 0.85f, taille = 5f))
        modele("GEL", copy(mini = 0.9f, dur = 0.8f, taille = 7f))
        modele("ROLLER", copy(mini = 0.65f, taille = 6f))
        modele("SOUPLE", copy(mini = 0.3f, taille = 9f))
        modele("PINCEAU", copy(mini = 0.06f, courbe = 1.2f, taille = 22f))
        modele("PINCEAU_SEC", copy(unie = false, mini = 0.15f, debit = 0.9f, poils = 0.95f, taille = 26f))
        modele("MANGA", copy(mini = 0.03f, courbe = 2f, taille = 12f))
        modele("EPAIS", copy(mini = 1f, taille = 16f))
        modele("ENCRE", copy(mini = 0.7f, dur = 0.85f, grain = 0.35f, contraste = 1.5f, taille = 9f))
        modele("POINTILLE", copy(mini = 1f, ecart = 2.2f, taille = 8f))
        modele("PERLES", copy(mini = 0.3f, ecart = 1.05f, taille = 16f))
        modele("TIRETS", copy(mini = 1f, tirets = 4f, taille = 5f))
        modele("DOUBLE", copy(mini = 0.8f, fils = 2, taille = 14f))
        modele("TRIPLE", copy(mini = 0.8f, fils = 3, taille = 22f))
        modele("PORTEE", copy(mini = 1f, fils = 5, taille = 46f))
        modele("HACHURES", copy(mini = 0.8f, motif = Motif.HACHURES, maille = 0.25f, taille = 34f))
        modele("NEON", copy(mini = 1f, dur = 0f, neon = true, taille = 34f))
    }
    famille(Brosse.PLUME)
    Brosse.PLUME.p.run {
        modele("FINE", copy(mini = 0.15f, taille = 7f))
        modele("SOUPLE", copy(mini = 0.04f, courbe = 1.8f, taille = 24f))
        modele("RIGIDE", copy(mini = 0.55f, taille = 9f))
        modele("STYLOPLUME", copy(mini = 0.6f, plat = 0.55f, taille = 11f))
        modele("OIE", copy(mini = 0.2f, plat = 0.6f, grain = 0.4f, contraste = 2f, taille = 16f))
        modele("ROSEAU", copy(mini = 0.55f, plat = 0.5f, grain = 0.8f, contraste = 3.5f, taille = 20f))
        modele("SECHE", copy(unie = false, debit = 0.3f, poils = 1f, taille = 18f))
    }
    famille(Brosse.CALLIGRAPHIE)
    Brosse.CALLIGRAPHIE.p.run {
        modele("FIN", copy(taille = 12f))
        modele("LARGE", copy(plat = 0.12f, taille = 56f))
        modele("PLAT", copy(bec = 0f, plat = 0.12f, taille = 32f))
        modele("DROIT", copy(bec = 90f, plat = 0.12f, taille = 32f))
        modele("GOTHIQUE", copy(mini = 1f, bec = -40f, plat = 0.08f, taille = 40f))
        modele("GAUCHER", copy(bec = 45f, taille = 28f))
        modele("DOUBLE", copy(fils = 2, taille = 40f))
        modele("PINCEAU", copy(unie = false, mini = 0.15f, debit = 0.3f, plat = 0.45f, poils = 0.95f, taille = 44f))
        modele("PARCHEMIN", copy(grain = 0.85f, contraste = 3f, taille = 34f))
    }
    famille(Brosse.FEUTRE)
    Brosse.FEUTRE.p.run {
        modele("FIN", copy(taille = 8f))
        modele("LARGE", copy(taille = 44f))
        modele("BISEAUTE", copy(plat = 0.35f, taille = 34f))
        modele("ALCOOL", copy(plafond = 0.6f, mini = 0.95f, taille = 46f))
        modele("PINCEAU", copy(mini = 0.2f, taille = 30f))
        modele("USE", copy(unie = false, debit = 0.6f, grain = 0.9f, contraste = 3f, taille = 26f))
        modele("SEC", copy(unie = false, debit = 0.6f, poils = 0.95f, grain = 0.4f, taille = 34f))
        modele("TABLEAU", copy(unie = false, debit = 0.35f, poils = 0.35f, plafond = 0.85f, taille = 26f))
        modele("POINTS", copy(motif = Motif.POINTS, maille = 0.14f, taille = 70f))
        modele("LIGNES", copy(motif = Motif.LIGNES, maille = 0.12f, taille = 70f))
        modele("ECAILLES", copy(motif = Motif.ECAILLES, maille = 0.35f, taille = 90f))
        modele("VAGUES", copy(motif = Motif.VAGUES, maille = 0.18f, taille = 80f))
    }
    famille(Brosse.SURLIGNEUR)
    Brosse.SURLIGNEUR.p.run {
        modele("FIN", copy(taille = 20f))
        modele("LARGE", copy(taille = 80f))
        modele("ROND", copy(plat = 1f, taille = 40f))
        modele("PASTEL", copy(plafond = 0.2f))
        modele("HACHURES", copy(plafond = 0.5f, motif = Motif.HACHURES, maille = 0.2f, taille = 50f))
    }
    famille(Brosse.FUSAIN)
    Brosse.FUSAIN.p.run {
        modele("DUR", copy(dur = 0.75f, grain = 0.85f, debit = 0.6f, taille = 16f, contraste = 2.5f))
        modele("TENDRE", copy(dur = 0.25f, debit = 0.6f, taille = 50f, contraste = 1.3f))
        modele("SAULE", copy(plafond = 0.65f, debit = 0.35f, taille = 28f))
        modele("COMPRESSE", copy(force = 0.4f, debit = 0.95f, dur = 0.7f, plafond = 1f, taille = 30f, contraste = 2.8f))
        modele("CRAYON", copy(dur = 0.7f, debit = 0.7f, mini = 0.5f, taille = 12f, contraste = 2.5f))
        modele("PLAT", copy(plat = 0.2f, bec = 0f, penche = 0f, debit = 0.6f, contraste = 3f, taille = 110f))
        modele("POUDRE", copy(dur = 0f, debit = 0.14f, grain = 0.8f, penche = 0f, taille = 120f))
    }
    famille(Brosse.PASTEL)
    Brosse.PASTEL.p.run {
        modele("SEC", copy(grain = 0.9f, contraste = 4.5f))
        modele("GRAS", copy(grain = 0.35f, debit = 0.95f, poils = 0.3f, dur = 0.9f, taille = 44f))
        modele("TENDRE", copy(dur = 0.35f, grain = 0.5f, debit = 0.6f, taille = 56f))
        modele("CRAYON", copy(mini = 0.6f, taille = 14f))
        modele("PLAT", copy(plat = 0.25f, bec = 0f, penche = 0f, grain = 0.8f, contraste = 3.5f, taille = 110f))
        modele("POUDRE", copy(dur = 0f, debit = 0.16f, grain = 0.9f, penche = 0f, taille = 100f))
        modele("TOILE", copy(motif = Motif.TOILE, maille = 0.12f, penche = 0f, taille = 70f))
    }
    famille(Brosse.GOUACHE)
    Brosse.GOUACHE.p.run {
        modele("ROND", copy(mini = 0.15f, poils = 0.3f, taille = 30f))
        modele("FIN", copy(mini = 0.15f, poils = 0.25f, taille = 12f))
        modele("PLAT", copy(plat = 0.25f, mini = 0.85f, poils = 0.5f, taille = 60f))
        modele("EVENTAIL", copy(mini = 0.7f, debit = 0.5f, poils = 1f, plat = 0.35f, taille = 90f))
        modele("SECHE", copy(debit = 0.5f, poils = 1f, grain = 0.6f, taille = 60f))
        modele("COUVRANTE", copy(force = 0f, debit = 1f, poils = 0.1f, dur = 0.95f, taille = 50f))
        modele("LAVIS", copy(poils = 0.4f, dur = 0.6f, plafond = 0.45f, taille = 80f))
        modele("TAMPON", copy(mini = 0.9f, poils = 0f, grain = 1f, debit = 0.5f, dur = 0.5f, contraste = 5f, taille = 80f))
    }
    famille(Brosse.AQUARELLE)
    Brosse.AQUARELLE.p.run {
        modele("LAVIS", copy(mini = 0.85f, plafond = 0.25f, taille = 140f))
        modele("DETAIL", copy(mini = 0.2f, plafond = 0.6f, taille = 16f))
        modele("PLATE", copy(plat = 0.3f, mini = 0.85f, taille = 90f))
        modele("GRAIN", copy(grain = 0.7f, contraste = 2f, taille = 70f))
        modele("SECHE", copy(poils = 0.9f, grain = 0.5f, taille = 60f))
        modele("HUMIDE", copy(dur = 0.1f, plafond = 0.35f, taille = 100f))
        modele("FONCEE", copy(debit = 0.6f, plafond = 0.75f, taille = 40f))
        modele("TACHES", copy(semis = 1.6f, mini = 0.9f, plafond = 0.5f, taille = 130f))
    }
    famille(Brosse.AEROGRAPHE)
    Brosse.AEROGRAPHE.p.run {
        modele("FIN", copy(bruit = 0.2f, debit = 0.12f, taille = 34f))
        modele("DOUX", copy(bruit = 0f, debit = 0.04f, taille = 220f))
        modele("DENSE", copy(bruit = 0.15f, debit = 0.2f, taille = 90f))
        modele("NET", copy(dur = 0.5f, debit = 0.1f))
        modele("GRAIN", copy(bruit = 1f, grain = 0.8f, debit = 0.12f, contraste = 4f))
        modele("TRAME", copy(motif = Motif.POINTS, maille = 0.08f, debit = 0.35f, taille = 160f))
        modele("LUEUR", copy(bruit = 0f, neon = true, debit = 0.45f, taille = 90f))
    }
    famille(Brosse.CRAIE)
    Brosse.CRAIE.p.run {
        modele("FINE", copy(taille = 12f))
        modele("GROSSE", copy(taille = 70f, contraste = 5.5f))
        modele("TABLEAU", copy(debit = 0.5f, contraste = 3f, bruit = 0.35f, taille = 26f))
        modele("PLAT", copy(plat = 0.22f, bec = 0f, taille = 110f))
        modele("TROTTOIR", copy(contraste = 8f, dur = 0.6f, taille = 90f))
        modele("EFFACEE", copy(debit = 0.2f, dur = 0.2f, plafond = 0.55f, contraste = 1.6f, taille = 70f))
    }
    famille(Brosse.HUILE)
    Brosse.HUILE.p.run {
        modele("ROND", copy(mini = 0.3f, poils = 0.35f, taille = 32f))
        modele("DETAIL", copy(mini = 0.15f, poils = 0.2f, taille = 11f))
        modele("PLAT", copy(plat = 0.22f, mini = 0.9f, taille = 70f))
        modele("SOIES", copy(poils = 0.95f, debit = 0.8f, taille = 80f))
        modele("EVENTAIL", copy(poils = 1f, plat = 0.3f, debit = 0.5f, taille = 110f))
        modele("COUTEAU", copy(mini = 1f, plat = 0.1f, bec = 0f, poils = 0.25f, dur = 1f, taille = 90f))
        modele("SECHE", copy(poils = 0.95f, grain = 0.8f, contraste = 4f, debit = 0.6f, taille = 70f))
        modele("GLACIS", copy(plafond = 0.3f, poils = 0.3f, dur = 0.6f, taille = 110f))
    }
    famille(Brosse.BOMBE)
    Brosse.BOMBE.p.run {
        modele("FINE", copy(taille = 50f))
        modele("LARGE", copy(taille = 280f))
        modele("GRAFFITI", copy(semis = 0f, dur = 0.35f, debit = 0.5f, bruit = 0.5f, taille = 60f))
        modele("PEINTURE", copy(semis = 0f, unie = true, dur = 0.8f, bruit = 0.12f, taille = 70f))
        modele("BROSSE", copy(semis = 2f, mini = 0.9f, taille = 60f))
        modele("NEIGE", copy(semis = 2.5f, dur = 0.3f, plafond = 0.9f, taille = 110f))
        modele("POUSSIERE", copy(semis = 1.2f, plafond = 0.45f, dur = 0.2f, taille = 160f))
    }
}

/** Les modèles d'une famille, celui d'origine en premier. */
fun modelesDe(b: Brosse) = VARIANTES.filter { it.famille == b }
