package com.thinkar.sample

import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thinkar.kit.GlassAiScreen
import com.thinkar.kit.GlassCapability
import com.thinkar.kit.GlassClient
import kotlinx.coroutines.delay

/** The glass AI screen with no AI server: each button sends one command, so a partner can see what the glass does with it. */
@Composable
fun AiScreenScreen(onBack: () -> Unit) {
    val screen = GlassClient.shared.aiScreen
    val scope = rememberCallScope()
    val call = rememberCallStatus()
    var reply by remember { mutableStateOf("Sunny and 24 degrees, with a light breeze from the sea.") }
    var card by remember { mutableStateOf(CardKind.WEATHER) }
    val idle = !call.isRunning
    val send: (suspend () -> Unit) -> Unit = { work -> scope.send(call, work) }

    FormScreen("AI screen", onBack) {
        Section(
            "Screen",
            footer = "Open keeps the glass mic off; Open and listen turns it on. Close takes a V1 glass to its menu. On an Ultra the AI screen is its home screen, so Close clears the reply or card and stays there.",
        ) {
            ActionRow("Open", enabled = idle) { send { screen.open() } }
            ActionRow("Open and listen", enabled = idle) { send { screen.open(listening = true) } }
            ActionRow("Close", enabled = idle) { send { screen.close() } }
        }
        // A V1 glass draws its own animation, so only a glass that shows the status gets these.
        if (GlassCapability.AI_SCREEN_STATUS in glassState().glass?.capabilities.orEmpty()) {
            Section("Status", footer = "Moves the glass's animation while its AI screen is up. An Ultra animates only listening and thinking; idle and done show the still image, idle also clears the reply, and listening or thinking goes back to idle after 30 seconds.") {
                GlassAiScreen.Status.entries.forEach { status ->
                    ActionRow(status.name.lowercase().replaceFirstChar(Char::uppercase), enabled = idle) { send { screen.setStatus(status) } }
                }
            }
        }
        Section(
            "Conversation",
            footer = "Each reply replaces the one before; Open starts a new turn. Type the reply out sends it a word at a time.",
        ) {
            TextRow("Reply", reply, { reply = it }, singleLine = false)
            ActionRow("Send reply", enabled = idle) { send { screen.showReply(reply) } }
            ActionRow("Type the reply out", enabled = idle) { send { typeOut(screen, reply) } }
        }
        Section("Card") {
            SingleChoiceSegmentedButtonRow {
                CardKind.entries.forEachIndexed { index, kind ->
                    SegmentedButton(
                        selected = card == kind,
                        onClick = { card = kind },
                        shape = SegmentedButtonDefaults.itemShape(index, CardKind.entries.size),
                    ) { Text(kind.title) }
                }
            }
            val build = cardFields(card)
            ActionRow("Show card", enabled = idle) { send { screen.show(build()) } }
        }
        CallErrorRow(call)
    }
}

/** The reply so far, a word at a time, as an AI would stream it. */
private suspend fun typeOut(screen: GlassAiScreen, text: String) {
    var shown = ""
    for (word in text.split(" ").filter(String::isNotEmpty)) {
        shown = if (shown.isEmpty()) word else "$shown $word"
        screen.showReply(shown)
        delay(Theme.Timing.typingStep)
    }
}

private enum class CardKind(val title: String) { WEATHER("Weather"), NEWS("News"), SPORTS("Sports"), STOCK("Stock") }

/** The fields for [kind], and a function that builds the card from them. */
@Composable
private fun cardFields(kind: CardKind): () -> GlassAiScreen.Card {
    var date by remember { mutableStateOf("Wed 3 Dec") }
    TextRow("Date", date, { date = it })
    when (kind) {
        CardKind.WEATHER -> {
            var temperature by remember { mutableStateOf("24°C") }
            var summary by remember { mutableStateOf("Sunny") }
            var icon by remember { mutableStateOf(GlassAiScreen.WeatherIcon.SUNNY) }
            TextRow("Temperature", temperature, { temperature = it })
            TextRow("Summary", summary, { summary = it })
            ChoiceRow("Sky", GlassAiScreen.WeatherIcon.entries.map { it to it.name.lowercase().replaceFirstChar(Char::uppercase) }, icon) { icon = it }
            return { GlassAiScreen.Card.Weather(date, temperature, icon, summary) }
        }
        CardKind.NEWS -> {
            var first by remember { mutableStateOf("Smart glasses go on sale") }
            var second by remember { mutableStateOf("Rain expected this weekend") }
            var third by remember { mutableStateOf("Local team wins the cup") }
            TextRow("Headline 1", first, { first = it })
            TextRow("Headline 2", second, { second = it })
            TextRow("Headline 3", third, { third = it })
            return { GlassAiScreen.Card.News(date, listOf(first, second, third)) }
        }
        CardKind.SPORTS -> {
            var home by remember { mutableStateOf("Lions") }
            var homeScore by remember { mutableIntStateOf(2) }
            var away by remember { mutableStateOf("Tigers") }
            var awayScore by remember { mutableIntStateOf(1) }
            TextRow("Home team", home, { home = it })
            StepperRow("Home score: $homeScore", homeScore, 0..999) { homeScore = it }
            TextRow("Away team", away, { away = it })
            StepperRow("Away score: $awayScore", awayScore, 0..999) { awayScore = it }
            return { GlassAiScreen.Card.Sports(date, home, homeScore, away, awayScore) }
        }
        CardKind.STOCK -> {
            var name by remember { mutableStateOf("Example Corp") }
            var ticker by remember { mutableStateOf("EXMP") }
            var price by remember { mutableStateOf("123.45") }
            var change by remember { mutableStateOf("+1.2%") }
            TextRow("Company", name, { name = it })
            TextRow("Ticker", ticker, { ticker = it })
            TextRow("Price", price, { price = it })
            TextRow("Change", change, { change = it })
            return { GlassAiScreen.Card.Stock(date, name, ticker, price, change) }
        }
    }
}
