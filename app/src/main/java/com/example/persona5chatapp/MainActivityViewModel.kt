package com.example.persona5chatapp
import androidx.compose.ui.geometry.Size
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update


class MainActivityViewModel: ViewModel() {

    /*
    enum class Sender(
        @DrawableRes val image: Int,
        val color: Color,
    ){
        Ryuuji(R.drawable.p5_ryuji_sakamoto_im_icon, color = Color(0xFFF0EA40)),
        Ann(R.drawable.p5_ann_takamaki_im_icon, color = CustomPink),
        Yusuke(R.drawable.p5_yusuke_kitagawa_im_icon, color = Color(0xFF46ACC2))

    }*/
    val messages = listOf(
        Message(Sender.Ann, "Who am I?"),
        Message(Sender.Ryuuji, "Am I not unique?"),
        Message(Sender.Yusuke, "Maybe I'm not here at all"),
        Message(Sender.Makoto, "Look, the fakers. Blinding us with lies. The breakers of us all"),
        Message(Sender.Futaba, "Oh, it's useless"),
        Message(Sender.Haru, "Oh, it's useless"),
        Message(Sender.Ann, "What could it mean that we're here? Can we make a difference. If we don't break outta here?"),
        Message(Sender.Ryuuji, "Wake up"),
        Message(Sender.Yusuke, "Get up"),
        Message(Sender.Makoto, "Get out there!"),
        Message(Sender.Futaba, "Wake up, get up, get out there\n" +
                "Raise your voice against liars\n" +
                "Feed your anger like fire\n" +
                "Why does nobody want change?"),
        Message(Sender.Haru, "Just imagine you're out there"),

    )
    /*
    data class Message(
        val sender: Sender,
        val text: String,
    )*/
    private val _uiState = MutableStateFlow(TranscriptUiState())
    val uiState: StateFlow<TranscriptUiState> = _uiState

    fun setMessages(messages: List<Message>, avatarSize: Size) {
        _uiState.update { state ->
            state.copy(entries = messagesToEntries(messages, avatarSize))
        }
    }

    fun addMessage(message: Message, avatarSize: Size) {
        val newEntry = messagesToEntries(listOf(message), avatarSize).first()
        _uiState.update { state ->
            state.copy(entries = state.entries + newEntry)
        }
    }

    fun updateEntryCoordinates(entry: Entry, coords: LineCoordinates) {
        _uiState.update { state ->
            val updated = state.entries.map {
                if (it == entry) it.copy(lineCoordinates = coords) else it
            }
            state.copy(entries = updated)
        }
    }
    override fun onCleared() {
        super.onCleared()
    }
}