package app.sotaque.feature.library

/** Letras ou caracteres que se confundem e o jeito de diferenciar. */
data class Lookalikes(val symbols: List<String>, val tip: String)

/** Um degrau da escada: o que se lê e o que quer dizer. */
data class Step(val text: String, val reading: String, val meaning: String)

fun lookalikes(languageCode: String): List<Lookalikes> = when (languageCode) {
    "zh" -> listOf(
        Lookalikes(listOf("人", "大"), "人 é a pessoa andando. 大 é a pessoa de braços abertos: \"desse tamanho!\"."),
        Lookalikes(listOf("大", "天"), "天 é o 大 com um traço em cima: o que está acima da pessoa, o céu."),
        Lookalikes(listOf("日", "月", "口"), "口 é vazio (boca). 日 tem um traço no meio (sol). 月 tem dois traços e as pernas compridas (lua)."),
        Lookalikes(listOf("一", "二", "三"), "Conte os traços: um, dois, três."),
        Lookalikes(listOf("十", "土", "上"), "十 é só a cruz (dez). 土 tem um chão embaixo (terra). 上 tem o risquinho para o lado (em cima)."),
        Lookalikes(listOf("上", "下"), "Olhe de que lado da linha está o resto: acima é 上, abaixo é 下."),
        Lookalikes(listOf("木", "米"), "木 é a árvore. 米 (arroz) tem dois grãos a mais em cima."),
        Lookalikes(listOf("买", "卖"), "卖 (vender) é o 买 (comprar) com um 十 em cima: quem vende tem a mais para dar."),
        Lookalikes(listOf("那", "哪"), "哪 tem uma boca (口) na frente: é a versão de pergunta, \"onde/qual?\"."),
        Lookalikes(listOf("女", "子", "好"), "女 (mulher) + 子 (criança) juntas viram 好 (bom)."),
    )
    "ar" -> listOf(
        Lookalikes(listOf("ب", "ت", "ث"), "O mesmo barquinho: ب um ponto embaixo, ت dois em cima, ث três em cima."),
        Lookalikes(listOf("ج", "ح", "خ"), "A mesma curva: ج ponto dentro, ح sem ponto, خ ponto em cima."),
        Lookalikes(listOf("د", "ذ"), "ذ é o د com um ponto."),
        Lookalikes(listOf("ر", "ز"), "ز é o ر com um ponto. Os dois descem abaixo da linha, o د não."),
        Lookalikes(listOf("س", "ش"), "Três dentinhos; ش ganha três pontos."),
        Lookalikes(listOf("ص", "ض"), "O laço fechado; ض ganha um ponto."),
        Lookalikes(listOf("ط", "ظ"), "Laço com um mastro; ظ ganha um ponto."),
        Lookalikes(listOf("ع", "غ"), "غ é o ع com um ponto."),
        Lookalikes(listOf("ف", "ق"), "ف tem um ponto e fica na linha; ق tem dois e a volta desce."),
        Lookalikes(listOf("ن", "ب"), "ن é uma tigela funda com o ponto em cima; ب é rasa com o ponto embaixo."),
    )
    else -> emptyList()
}

/** Do caractere (ou das letras soltas) à palavra e à frase. */
fun ladders(languageCode: String): List<List<Step>> = when (languageCode) {
    "zh" -> listOf(
        listOf(Step("人", "rén", "pessoa"), Step("大人", "dàrén", "adulto"), Step("两个大人", "liǎng gè dàrén", "dois adultos")),
        listOf(Step("好", "hǎo", "bom"), Step("你好", "nǐ hǎo", "olá"), Step("你好吗？", "nǐ hǎo ma?", "como vai?")),
        listOf(Step("茶", "chá", "chá"), Step("喝茶", "hē chá", "beber chá"), Step("我喝茶", "wǒ hē chá", "eu bebo chá")),
        listOf(Step("钱", "qián", "dinheiro"), Step("多少钱", "duōshao qián", "quanto custa"), Step("这个多少钱？", "zhège duōshao qián?", "quanto custa isso?")),
        listOf(Step("肉", "ròu", "carne"), Step("鸡肉", "jīròu", "frango"), Step("我要鸡肉", "wǒ yào jīròu", "eu quero frango")),
        listOf(Step("米", "mǐ", "arroz"), Step("大米", "dàmǐ", "arroz (no mercado)"), Step("有没有大米？", "yǒu méiyǒu dàmǐ?", "tem arroz?")),
        listOf(Step("学", "xué", "estudar"), Step("学生", "xuésheng", "estudante"), Step("我是学生", "wǒ shì xuésheng", "eu sou estudante")),
        listOf(Step("火 + 山", "huǒ + shān", "fogo + montanha"), Step("火山", "huǒshān", "vulcão"), Step("这是火山", "zhè shì huǒshān", "isto é um vulcão")),
    )
    "ar" -> listOf(
        listOf(Step("ب ا ب", "ba · alif · ba", "letras soltas"), Step("باب", "bab", "porta"), Step("الباب كبير", "al-bab kabir", "a porta é grande")),
        listOf(Step("ك ت ا ب", "kaf · ta · alif · ba", "letras soltas"), Step("كتاب", "kitab", "livro"), Step("هذا كتاب", "hadha kitab", "isto é um livro")),
        listOf(Step("ب ي ت", "ba · ya · ta", "letras soltas"), Step("بيت", "bayt", "casa"), Step("بيتي كبير", "bayti kabir", "minha casa é grande")),
        listOf(Step("ق م ر", "qaf · mim · ra", "letras soltas"), Step("قمر", "qamar", "lua"), Step("القمر جميل", "al-qamar jamil", "a lua é bonita")),
        listOf(Step("ا ب", "alif · ba", "letras soltas"), Step("أب", "ab", "pai"), Step("أبي هنا", "abi huna", "meu pai está aqui")),
    )
    else -> emptyList()
}
