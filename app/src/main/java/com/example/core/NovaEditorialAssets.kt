package com.example.core

data class EditorialSubject(
    val id: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String,
    val attribution: String,
    val sourcePageUrl: String,
    val explorePrompt: String
)

object NovaEditorialAssets {
    val honeyBadger = EditorialSubject(
        id = "honey_badger",
        category = "WILDLIFE",
        title = "Honey Badger",
        subtitle = "Fearless adaptability and problem-solving in arid habitats.",
        imageUrl = "https://thumb.wikimedia.org/wikipedia/commons/thumb/4/42/Honey_Badger.jpg/1280px-Honey_Badger.jpg",
        attribution = "Photo: Sumeet Moghe · CC BY-SA 4.0",
        sourcePageUrl = "https://commons.wikimedia.org/wiki/File:Honey_Badger.jpg",
        explorePrompt = "Tell me about the behavioral intelligence and adaptations of the honey badger (Mellivora capensis)."
    )

    val saturn = EditorialSubject(
        id = "saturn",
        category = "OUR SOLAR SYSTEM",
        title = "Saturn",
        subtitle = "Cassini's portrait of planetary rings, resonance, and scale.",
        imageUrl = "https://upload.wikimedia.org/wikipedia/commons/b/b1/Saturn_-_PIA21046.jpg",
        attribution = "NASA / JPL-Caltech / SSI · Public domain",
        sourcePageUrl = "https://commons.wikimedia.org/wiki/File:Saturn_-_PIA21046.jpg",
        explorePrompt = "Explain the structure and orbital resonance of Saturn's ring system observed by Cassini."
    )

    val milkyWay = EditorialSubject(
        id = "milky_way",
        category = "DEEP SPACE",
        title = "Milky Way Galaxy",
        subtitle = "Billions of stars framing Earth's nocturnal horizon.",
        imageUrl = "https://d9-wret.s3.us-west-2.amazonaws.com/assets/palladium/production/s3fs-public/thumbnails/image/A.BARTH_.15.MILKYWAY.05252019.jpg",
        attribution = "Robert Barth / USGS · Public domain",
        sourcePageUrl = "https://www.usgs.gov/media/images/milky-way",
        explorePrompt = "How do astronomers map the spiral arms and galactic core of the Milky Way?"
    )

    val tanzanite = EditorialSubject(
        id = "tanzanite",
        category = "TANZANIA'S GEM",
        title = "Tanzanite",
        subtitle = "Trichroic blue-violet zoisite found exclusively near Mererani.",
        imageUrl = "https://upload.wikimedia.org/wikipedia/commons/e/e0/Tanzanite.jpg",
        attribution = "Ville Koistinen · CC BY-SA",
        sourcePageUrl = "https://commons.wikimedia.org/wiki/File:Tanzanite.jpg",
        explorePrompt = "What gives Tanzanite its rare blue-violet trichroism and why is it geologically unique to northern Tanzania?"
    )

    val allSubjects = listOf(honeyBadger, saturn, milkyWay, tanzanite)
}
