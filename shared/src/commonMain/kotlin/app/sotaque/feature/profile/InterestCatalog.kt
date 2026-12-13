package app.sotaque.feature.profile

import app.sotaque.resources.Res
import app.sotaque.resources.ic_art
import app.sotaque.resources.ic_food
import app.sotaque.resources.ic_games
import app.sotaque.resources.ic_music
import app.sotaque.resources.ic_nature
import app.sotaque.resources.ic_school
import app.sotaque.resources.ic_science
import app.sotaque.resources.ic_screen
import app.sotaque.resources.ic_sports
import app.sotaque.resources.ic_tech
import app.sotaque.resources.ic_work
import org.jetbrains.compose.resources.DrawableResource

/**
 * Um interesse: `value` é o do core-api; `ask` e `suggestions` abrem o "quais?" depois de marcar.
 */
data class Interest(val value: String, val label: String, val ask: String? = null, val suggestions: List<String> = emptyList())

data class InterestGroup(val title: String, val icon: DrawableResource, val interests: List<Interest>)

val InterestGroups: List<InterestGroup> = listOf(
    InterestGroup("Música", Res.drawable.ic_music, listOf(
        Interest("music", "Música em geral", "Quais artistas?", listOf("Stromae", "Taylor Swift", "Bad Bunny", "Jay Chou", "Fairuz")),
        Interest("rap", "Rap e trap", "Quais?", listOf("Racionais", "Kendrick Lamar", "Orelsan", "Travis Scott")),
        Interest("rock", "Rock e metal", "Quais bandas?", listOf("Arctic Monkeys", "Metallica", "Queen", "Linkin Park")),
        Interest("kpop", "K-pop", "Quais grupos?", listOf("BTS", "BLACKPINK", "Stray Kids")),
        Interest("brazilian_music", "Música brasileira", "Quais?", listOf("Djavan", "Liniker", "Jorge Ben")),
    )),
    InterestGroup("Telas", Res.drawable.ic_screen, listOf(
        Interest("series", "Séries", "Quais séries?", listOf("Lupin", "Breaking Bad", "Dark", "La Casa de Papel", "Friends")),
        Interest("movies", "Filmes", "Quais filmes?", listOf("Interestelar", "Amélie Poulain", "Parasita", "Senhor dos Anéis")),
        Interest("anime", "Anime e mangá", "Quais?", listOf("Naruto", "One Piece", "Attack on Titan", "Jujutsu Kaisen")),
        Interest("books", "Livros", "Quais livros ou autores?", listOf("O Pequeno Príncipe", "Harry Potter", "Camus", "Machado de Assis")),
    )),
    InterestGroup("Jogos", Res.drawable.ic_games, listOf(
        Interest("games", "Games", "Quais jogos?", listOf("Elden Ring", "Minecraft", "Valorant", "Hollow Knight", "League of Legends", "Dark Souls", "Sekiro")),
        Interest("esports", "E-sports", "Quais times ou jogos?", listOf("LOUD", "FURIA", "CS2", "VALORANT")),
    )),
    InterestGroup("Esportes", Res.drawable.ic_sports, listOf(
        Interest("football", "Futebol", "Quais times?", listOf("Flamengo", "Corinthians", "PSG", "Real Madrid")),
        Interest("basketball", "Basquete", "Quais times?", listOf("Lakers", "Warriors", "Celtics")),
        Interest("formula1", "Fórmula 1", "Quais pilotos ou equipes?", listOf("Ferrari", "Hamilton", "Verstappen", "Bortoleto")),
        Interest("gym", "Academia"),
        Interest("running", "Corrida"),
        Interest("martial_arts", "Lutas", "Quais?", listOf("Jiu-jitsu", "Boxe", "Muay thai")),
    )),
    InterestGroup("Comida e viagem", Res.drawable.ic_food, listOf(
        Interest("food", "Comida", "Que comidas?", listOf("Japonesa", "Italiana", "Árabe", "Chinesa")),
        Interest("cooking", "Cozinhar"),
        Interest("coffee", "Café"),
        Interest("travel", "Viagem", "Para onde?", listOf("França", "China", "Japão", "Egito", "Canadá")),
    )),
    InterestGroup("Trabalho", Res.drawable.ic_work, listOf(
        Interest("work", "Trabalho"),
        Interest("career", "Carreira"),
        Interest("business", "Negócios"),
        Interest("finance", "Finanças"),
    )),
    InterestGroup("Tecnologia", Res.drawable.ic_tech, listOf(
        Interest("tech", "Tecnologia"),
        Interest("programming", "Programação", "Quais linguagens?", listOf("Python", "Rust", "Go", "JavaScript", "Java")),
        Interest("data", "Dados"),
        Interest("ai", "Inteligência artificial"),
    )),
    InterestGroup("Ciência e ideias", Res.drawable.ic_science, listOf(
        Interest("science", "Ciência", "Quais áreas?", listOf("Física", "Biologia", "Neurociência")),
        Interest("space", "Espaço"),
        Interest("history", "História", "Quais épocas?", listOf("Antiguidade", "Idade Média", "Século XX")),
        Interest("philosophy", "Filosofia"),
        Interest("psychology", "Psicologia"),
    )),
    InterestGroup("Arte e estilo", Res.drawable.ic_art, listOf(
        Interest("art", "Arte"),
        Interest("design", "Design"),
        Interest("photography", "Fotografia"),
        Interest("fashion", "Moda"),
    )),
    InterestGroup("Natureza", Res.drawable.ic_nature, listOf(
        Interest("nature", "Natureza"),
        Interest("pets", "Bichos", "Quais?", listOf("Gatos", "Cachorros")),
        Interest("cars", "Carros"),
    )),
    InterestGroup("Estudos", Res.drawable.ic_school, listOf(
        Interest("school", "Escola"),
        Interest("university", "Faculdade", "Que curso?", listOf("Computação", "Estatística", "Engenharia")),
        Interest("exchange", "Intercâmbio", "Onde?", listOf("França", "Canadá", "China", "Alemanha")),
    )),
)
