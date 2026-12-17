package com.example.grapevines.ui.catalog

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.grapevines.R

internal enum class WineCategory(@param:StringRes @get:StringRes val title: Int) {
    RED(R.string.catalog_tab_red),
    WHITE(R.string.catalog_tab_white),
    ROSE(R.string.catalog_tab_rose),
    CHAMPAGNE(R.string.catalog_tab_champagne),
    FRUIT(R.string.catalog_tab_fruit)
}

internal data class WineIllustration(
    @param:DrawableRes @get:DrawableRes val drawable: Int,
    val author: String,
    val source: String,
    val license: String,
    val licenseUrl: String,
    val resized: Boolean = false
)

internal data class Wine(
    val id: Int,
    val category: WineCategory,
    val name: String,
    val style: String,
    val region: String,
    val ingredients: String,
    val priceRubles: Int,
    val summary: String,
    val tastingNote: String,
    val pairing: String,
    val illustration: WineIllustration,
    val liked: Boolean? = null
) {
    val key get() = "local:$id"
}

private val redIllustration = WineIllustration(
    drawable = R.drawable.wine_red,
    author = "André Karwath (Aka)",
    source = "https://commons.wikimedia.org/wiki/File:Red_Wine_Glass.jpg",
    license = "CC BY-SA 2.5",
    licenseUrl = "https://creativecommons.org/licenses/by-sa/2.5/"
)

private val whiteIllustration = WineIllustration(
    drawable = R.drawable.wine_white,
    author = "André Karwath (Aka)",
    source = "https://commons.wikimedia.org/wiki/File:White_Wine_Glas.jpg",
    license = "CC BY-SA 2.5",
    licenseUrl = "https://creativecommons.org/licenses/by-sa/2.5/"
)

private val roseIllustration = WineIllustration(
    drawable = R.drawable.wine_rose,
    author = "Acabashi",
    source = "https://commons.wikimedia.org/wiki/File:Glass_of_ros%C3%A9_wine_Margate_Kent_England.jpg",
    license = "CC BY-SA 4.0",
    licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
    resized = true
)

private val champagneIllustration = WineIllustration(
    drawable = R.drawable.wine_champagne,
    author = "bgvjpe",
    source = "https://commons.wikimedia.org/wiki/File:Glass_of_champagne.jpg",
    license = "CC BY 2.0",
    licenseUrl = "https://creativecommons.org/licenses/by/2.0/",
    resized = true
)

private val fruitIllustration = WineIllustration(
    drawable = R.drawable.wine_fruit,
    author = "Chaojoker",
    source = "https://commons.wikimedia.org/wiki/File:Նռան_գինի.jpg",
    license = "CC BY-SA 3.0",
    licenseUrl = "https://creativecommons.org/licenses/by-sa/3.0/",
    resized = true
)

internal val wineSamples = listOf(
    Wine(
        id = 1,
        category = WineCategory.RED,
        name = "Бургундский пино нуар",
        style = "Красное сухое",
        region = "Бургундия, Франция",
        ingredients = "Пино нуар",
        priceRubles = 3200,
        summary = "Лёгкое красное с вишней, малиной и мягкими танинами.",
        tastingNote = "В аромате — красные ягоды и лёгкая нота лесной подстилки. " +
            "Во вкусе заметна свежая кислотность, в послевкусии остаётся кислая вишня.",
        pairing = "Запечённая утка или грибы на гриле.",
        illustration = redIllustration
    ),
    Wine(
        id = 4,
        category = WineCategory.RED,
        name = "Кьянти Классико",
        style = "Красное сухое",
        region = "Тоскана, Италия",
        ingredients = "Санджовезе",
        priceRubles = 2900,
        summary = "Кислая вишня, фиалка и сухие травы.",
        tastingNote = "Яркая кислотность освежает вкус, а плотные танины оставляют пряный финиш.",
        pairing = "Паста с томатным соусом.",
        illustration = redIllustration
    ),
    Wine(
        id = 5,
        category = WineCategory.RED,
        name = "Риоха Крианса",
        style = "Красное сухое",
        region = "Риоха, Испания",
        ingredients = "Темпранильо",
        priceRubles = 2600,
        summary = "Спелая слива, табак и немного ванили.",
        tastingNote = "На первом плане спелые красные ягоды. Выдержка даёт мягкие древесные ноты.",
        pairing = "Баранина или выдержанный манчего.",
        illustration = redIllustration
    ),
    Wine(
        id = 6,
        category = WineCategory.RED,
        name = "Мальбек из Мендосы",
        style = "Красное сухое",
        region = "Мендоса, Аргентина",
        ingredients = "Мальбек",
        priceRubles = 2300,
        summary = "Ежевика, чернослив и какао.",
        tastingNote = "Плотное тело и бархатистые танины. В долгом финише — горький шоколад.",
        pairing = "Говядина на гриле.",
        illustration = redIllustration
    ),
    Wine(
        id = 2,
        category = WineCategory.WHITE,
        name = "Шабли",
        style = "Белое сухое",
        region = "Шабли, Бургундия, Франция",
        ingredients = "Шардоне",
        priceRubles = 3600,
        summary = "Свежее белое с зелёным яблоком, лимоном и минеральным послевкусием.",
        tastingNote = "Зелёное яблоко и цедра лимона выходят на первый план. " +
            "Высокая кислотность подчёркивает сухой вкус, а в финале появляется нота мокрого камня.",
        pairing = "Устрицы или белая рыба с лимоном.",
        illustration = whiteIllustration
    ),
    Wine(
        id = 7,
        category = WineCategory.WHITE,
        name = "Мозельский рислинг",
        style = "Белое полусухое",
        region = "Мозель, Германия",
        ingredients = "Рислинг",
        priceRubles = 2500,
        summary = "Лайм, белый персик и живая кислотность.",
        tastingNote = "Лёгкая сладость смягчает цитрусовую кислотность. В финале заметна нота сланца.",
        pairing = "Пряная лапша с курицей.",
        illustration = whiteIllustration
    ),
    Wine(
        id = 8,
        category = WineCategory.WHITE,
        name = "Совиньон из Мальборо",
        style = "Белое сухое",
        region = "Мальборо, Новая Зеландия",
        ingredients = "Совиньон блан",
        priceRubles = 2800,
        summary = "Маракуйя, крыжовник и свежая трава.",
        tastingNote = "Выразительный аромат тропических фруктов, сочная кислотность и чистый сухой финиш.",
        pairing = "Салат с козьим сыром.",
        illustration = whiteIllustration
    ),
    Wine(
        id = 9,
        category = WineCategory.WHITE,
        name = "Альбариньо",
        style = "Белое сухое",
        region = "Риас-Байшас, Испания",
        ingredients = "Альбариньо",
        priceRubles = 2700,
        summary = "Лимон, груша и лёгкая солоноватость.",
        tastingNote = "В аромате свежие цитрусы и белые цветы. В послевкусии остаётся морская солоноватость.",
        pairing = "Мидии или запечённый осьминог.",
        illustration = whiteIllustration
    ),
    Wine(
        id = 3,
        category = WineCategory.ROSE,
        name = "Прованское розе",
        style = "Розовое сухое",
        region = "Прованс, Франция",
        ingredients = "Гренаш, сенсо",
        priceRubles = 2400,
        summary = "Лёгкое розовое с земляникой, белым персиком и сухим финишем.",
        tastingNote = "В аромате — свежая земляника и белый персик. " +
            "Во вкусе лёгкое тело и умеренная кислотность, в финале — нота грейпфрута.",
        pairing = "Салат нисуаз или креветки на гриле.",
        illustration = roseIllustration
    ),
    Wine(
        id = 10,
        category = WineCategory.ROSE,
        name = "Розе из Тавеля",
        style = "Розовое сухое",
        region = "Долина Роны, Франция",
        ingredients = "Гренаш, сенсо, сира",
        priceRubles = 2800,
        summary = "Малина, вишня и перечный финиш.",
        tastingNote = "Плотное для розе тело. За спелыми ягодами раскрываются перец и сухие травы.",
        pairing = "Овощи на гриле или колбаски.",
        illustration = roseIllustration
    ),
    Wine(
        id = 11,
        category = WineCategory.ROSE,
        name = "Наваррское росадо",
        style = "Розовое сухое",
        region = "Наварра, Испания",
        ingredients = "Гарнача",
        priceRubles = 1850,
        summary = "Земляника и красная смородина.",
        tastingNote = "Сочный ягодный вкус со свежей кислотностью и лёгкой цитрусовой горчинкой.",
        pairing = "Пинчос с печёным перцем.",
        illustration = roseIllustration
    ),
    Wine(
        id = 12,
        category = WineCategory.ROSE,
        name = "Кьяретто ди Бардолино",
        style = "Розовое сухое",
        region = "Венето, Италия",
        ingredients = "Корвина, рондинелла",
        priceRubles = 2100,
        summary = "Грейпфрут, красная ягода и белые цветы.",
        tastingNote = "Лёгкое и свежее розе с тонкой цветочной нотой и сухим цитрусовым послевкусием.",
        pairing = "Брускетта с томатами.",
        illustration = roseIllustration
    ),
    Wine(
        id = 13,
        category = WineCategory.CHAMPAGNE,
        name = "Шампань Брют",
        style = "Белое шампанское",
        region = "Шампань, Франция",
        ingredients = "Шардоне, пино нуар, пино менье",
        priceRubles = 5800,
        summary = "Яблоко, лимон и тёплая бриошь.",
        tastingNote = "Мелкие пузырьки, свежая кислотность и лёгкая хлебная нота в финише.",
        pairing = "Устрицы или картофельные чипсы.",
        illustration = champagneIllustration
    ),
    Wine(
        id = 14,
        category = WineCategory.CHAMPAGNE,
        name = "Блан де Блан",
        style = "Белое шампанское, брют",
        region = "Кот-де-Блан, Шампань, Франция",
        ingredients = "Шардоне",
        priceRubles = 7200,
        summary = "Лимонная цедра, мел и белые цветы.",
        tastingNote = "Тонкий цитрусовый аромат. Высокая кислотность подчёркивает минеральный финал.",
        pairing = "Тартар из морского гребешка.",
        illustration = champagneIllustration
    ),
    Wine(
        id = 15,
        category = WineCategory.CHAMPAGNE,
        name = "Блан де Нуар",
        style = "Белое шампанское, экстра-брют",
        region = "Монтань-де-Реймс, Шампань, Франция",
        ingredients = "Пино нуар",
        priceRubles = 7800,
        summary = "Красное яблоко, айва и поджаренный хлеб.",
        tastingNote = "Объёмный вкус с мелкими пузырьками. В сухом финише — яблочная кожица и тост.",
        pairing = "Запечённая курица.",
        illustration = champagneIllustration
    ),
    Wine(
        id = 16,
        category = WineCategory.CHAMPAGNE,
        name = "Миллезимный брют",
        style = "Белое шампанское одного урожая",
        region = "Шампань, Франция",
        ingredients = "Шардоне, пино нуар",
        priceRubles = 9200,
        summary = "Печёное яблоко, фундук и бриошь.",
        tastingNote = "Выдержка добавляет ореховые и хлебные ноты. В финале остаётся свежая лимонная кислотность.",
        pairing = "Гребешки в сливочном соусе.",
        illustration = champagneIllustration
    ),
    Wine(
        id = 17,
        category = WineCategory.FRUIT,
        name = "Гранатовое вино",
        style = "Фруктовое полусухое",
        region = "Армения",
        ingredients = "Гранат",
        priceRubles = 1400,
        summary = "Сочный гранат и терпкий финиш.",
        tastingNote = "Выразительная кислотность граната уравновешена лёгкой сладостью и мягкой терпкостью.",
        pairing = "Запечённые баклажаны.",
        illustration = fruitIllustration
    ),
    Wine(
        id = 18,
        category = WineCategory.FRUIT,
        name = "Вишнёвое вино",
        style = "Фруктовое полусладкое",
        region = "Сербия",
        ingredients = "Вишня",
        priceRubles = 1300,
        summary = "Кислая вишня и миндальное послевкусие.",
        tastingNote = "Сладость смягчает кислотность вишни, а в послевкусии проявляется лёгкая миндальная нота.",
        pairing = "Тёмный шоколад.",
        illustration = fruitIllustration
    ),
    Wine(
        id = 19,
        category = WineCategory.FRUIT,
        name = "Вино из чёрной смородины",
        style = "Ягодное полусухое",
        region = "Карелия, Россия",
        ingredients = "Чёрная смородина",
        priceRubles = 1150,
        summary = "Чёрная смородина и свежий ягодный финиш.",
        tastingNote = "Насыщенный аромат смородины и её листа; вкус терпкий, с заметной кислотностью.",
        pairing = "Утка или мягкий сливочный сыр.",
        illustration = fruitIllustration
    ),
    Wine(
        id = 20,
        category = WineCategory.FRUIT,
        name = "Ежевичное вино",
        style = "Ягодное полусладкое",
        region = "Хорватия",
        ingredients = "Ежевика",
        priceRubles = 1500,
        summary = "Спелая ежевика и лёгкая терпкость.",
        tastingNote = "Густой аромат тёмных ягод, мягкая сладость и свежая кислинка в конце глотка.",
        pairing = "Шоколадный тарт.",
        illustration = fruitIllustration
    )
)

internal val wineSamplesByCategory = wineSamples.groupBy(Wine::category)
