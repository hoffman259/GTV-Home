package com.gtvhome.launcher.data

data class NationalParkPhoto(
    val parkName: String,
    val landmark: String,
    val state: String,
    val imageUrl: String
) {
    val caption: String
        get() = "$parkName • $landmark, $state"
}

object NationalParkPhotos {
    val all: List<NationalParkPhoto> = listOf(
        NationalParkPhoto(
            parkName = "Yosemite National Park",
            landmark = "Half Dome & Bridalveil Fall",
            state = "California",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/31/2016-04-18_055_Half_Dome_and_Bridalveil_Falls_from_Tunnel_View_Yosemite_National_Park.jpg/1920px-2016-04-18_055_Half_Dome_and_Bridalveil_Falls_from_Tunnel_View_Yosemite_National_Park.jpg"
        ),
        NationalParkPhoto(
            parkName = "Grand Canyon National Park",
            landmark = "South Rim",
            state = "Arizona",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/8/8b/Grand_Canyon_%28Arizona%2C_USA%29%2C_South_Rim_nahe_Tusayan_--_2012_--_5771.jpg/1920px-Grand_Canyon_%28Arizona%2C_USA%29%2C_South_Rim_nahe_Tusayan_--_2012_--_5771.jpg"
        ),
        NationalParkPhoto(
            parkName = "Grand Teton National Park",
            landmark = "Teton Range Reflection",
            state = "Wyoming",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c6/Mountains_Reflecting_-_Grand_Teton_National_Park.jpg/1920px-Mountains_Reflecting_-_Grand_Teton_National_Park.jpg"
        ),
        NationalParkPhoto(
            parkName = "Glacier National Park",
            landmark = "Lake McDonald",
            state = "Montana",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/5/53/Lake_McDonald_from_Lake_McDonald_Village%2C_Glacier_National_Park%2C_West_Glacier%2C_MT.jpg/1920px-Lake_McDonald_from_Lake_McDonald_Village%2C_Glacier_National_Park%2C_West_Glacier%2C_MT.jpg"
        ),
        NationalParkPhoto(
            parkName = "Yellowstone National Park",
            landmark = "Grand Prismatic Spring",
            state = "Wyoming",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/0/0b/Aerial_image_of_Grand_Prismatic_Spring_%28view_from_the_south%29.jpg/1920px-Aerial_image_of_Grand_Prismatic_Spring_%28view_from_the_south%29.jpg"
        ),
        NationalParkPhoto(
            parkName = "Bryce Canyon National Park",
            landmark = "Bryce Amphitheater",
            state = "Utah",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/9/93/Bryce_Amphitheater_from_Sunrise_Point%2C_Bryce_Canyon_National_Park%2C_Utah.jpg/1920px-Bryce_Amphitheater_from_Sunrise_Point%2C_Bryce_Canyon_National_Park%2C_Utah.jpg"
        ),
        NationalParkPhoto(
            parkName = "Arches National Park",
            landmark = "Delicate Arch",
            state = "Utah",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/5/53/ArchesNationalParkDelicateArch.jpg/1920px-ArchesNationalParkDelicateArch.jpg"
        ),
        NationalParkPhoto(
            parkName = "Rocky Mountain National Park",
            landmark = "Dream Lake",
            state = "Colorado",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/a/ae/Dream_Lake%2C_Rocky_Mountain_National_Park_%2832830925697%29.jpg/1920px-Dream_Lake%2C_Rocky_Mountain_National_Park_%2832830925697%29.jpg"
        ),
        NationalParkPhoto(
            parkName = "Zion National Park",
            landmark = "Kolob Canyons",
            state = "Utah",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/1/17/Kolob_Canyons_part_of_Zion_National_Park.JPG/1920px-Kolob_Canyons_part_of_Zion_National_Park.JPG"
        ),
        NationalParkPhoto(
            parkName = "Crater Lake National Park",
            landmark = "Crater Lake",
            state = "Oregon",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/38/Crater_Lake%2C_OR_%28DSC_0020%29.jpg/1920px-Crater_Lake%2C_OR_%28DSC_0020%29.jpg"
        ),
        NationalParkPhoto(
            parkName = "Mount Rainier National Park",
            landmark = "Reflection Lake",
            state = "Washington",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c2/Mount_Rainier_-_HCP_-_October_17%2C_2022_-_045_-_Reflection_Lake.jpg/1920px-Mount_Rainier_-_HCP_-_October_17%2C_2022_-_045_-_Reflection_Lake.jpg"
        ),
        NationalParkPhoto(
            parkName = "Acadia National Park",
            landmark = "Jordan Pond",
            state = "Maine",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/39/Acadia_national_park_jordan_pond.JPG/1920px-Acadia_national_park_jordan_pond.JPG"
        ),
        NationalParkPhoto(
            parkName = "Olympic National Park",
            landmark = "Hurricane Ridge",
            state = "Washington",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/5/5f/Hurricane_Ridge_%28Olympic_National_Park%29_-_panoramio.jpg"
        ),
        NationalParkPhoto(
            parkName = "Denali National Park",
            landmark = "Wonder Lake & Mount Denali",
            state = "Alaska",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/70/Denali_National_Park_Wonder_Lake_3264px.jpg/1920px-Denali_National_Park_Wonder_Lake_3264px.jpg"
        ),
        NationalParkPhoto(
            parkName = "Great Smoky Mountains National Park",
            landmark = "Blue Ridge Mist",
            state = "Tennessee & North Carolina",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/a/ad/Great_Smoky_Mountains_-_55479894586.jpg/1920px-Great_Smoky_Mountains_-_55479894586.jpg"
        ),
        NationalParkPhoto(
            parkName = "Canyonlands National Park",
            landmark = "Mesa Arch",
            state = "Utah",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/4/48/2021_Mesa_Arch_01.jpg/1920px-2021_Mesa_Arch_01.jpg"
        ),
        NationalParkPhoto(
            parkName = "Joshua Tree National Park",
            landmark = "Mojave Sunset",
            state = "California",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/0/0c/Joshua_Tree_National_Park_Sunset.jpg/1920px-Joshua_Tree_National_Park_Sunset.jpg"
        ),
        NationalParkPhoto(
            parkName = "Badlands National Park",
            landmark = "Painted Canyons",
            state = "South Dakota",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/0/0e/Badlands_National_Park%2C_South_Dakota_2014_10.jpg/1920px-Badlands_National_Park%2C_South_Dakota_2014_10.jpg"
        ),
        NationalParkPhoto(
            parkName = "Sequoia National Park",
            landmark = "Forester Pass, Sierra Nevada",
            state = "California",
            imageUrl = "https://upload.wikimedia.org/wikipedia/commons/f/f0/Forester-Pass-Sequoia-National-Park.jpg"
        )
    )
}
