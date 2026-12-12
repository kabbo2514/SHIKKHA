package com.nctb.learn.feature.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nctb.learn.core.data.BlockedRow
import com.nctb.learn.core.data.ChatMessage
import com.nctb.learn.core.data.FriendRequestRow
import com.nctb.learn.core.data.FriendRow
import com.nctb.learn.core.data.LeaderRow
import com.nctb.learn.core.data.Repo
import com.nctb.learn.core.data.StudentRow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The three segments of the Social tab, in the demo's order. */
enum class SocialSegment { Ranks, Friends, Chats }

data class SocialUiState(
    val segment: SocialSegment = SocialSegment.Ranks,
    val period: String = "week",
    val rows: List<LeaderRow> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,

    // Friends
    val query: String = "",
    val results: List<StudentRow> = emptyList(),
    val searching: Boolean = false,
    val friends: List<FriendRow> = emptyList(),
    val incoming: List<FriendRequestRow> = emptyList(),
    val outgoing: List<FriendRequestRow> = emptyList(),
    val blocked: List<BlockedRow> = emptyList(),
    val friendsLoaded: Boolean = false,
    val friendsBusy: Boolean = false,
    /** Raw server code from the last action (sent, accepted, already_friends, ...). */
    val friendsNotice: String? = null,
    val friendsError: Boolean = false,
    /** The server's own message for that failure, so the cause is visible. */
    val friendsErrorText: String? = null,

    // Chat
    val myId: String? = null,
    /** The friend currently open in the chat view; null means the list is shown. */
    val chatWith: FriendRow? = null,
    val thread: List<ChatMessage> = emptyList(),
    val chatLoading: Boolean = false,
    val chatSending: Boolean = false,
    val chatError: String? = null
)

@HiltViewModel
class SocialViewModel @Inject constructor(
    private val repo: Repo
) : ViewModel() {

    private val _state = MutableStateFlow(SocialUiState())
    val state: StateFlow<SocialUiState> = _state.asStateFlow()

    init {
        loadRanks("week")
    }

    fun selectSegment(segment: SocialSegment) {
        _state.value = _state.value.copy(segment = segment)
        if (segment != SocialSegment.Ranks && !_state.value.friendsLoaded) loadFriends()
    }

    fun selectPeriod(period: String) {
        _state.value = _state.value.copy(period = period)
        loadRanks(period)
    }

    fun reload() = loadRanks(_state.value.period)

    private fun loadRanks(period: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val rows = runCatching { repo.leaderboard(period) }
            _state.value = _state.value.copy(
                rows = rows.getOrDefault(emptyList()),
                loading = false,
                error = rows.exceptionOrNull()?.let { it.message ?: it::class.simpleName }
            )
        }
    }

    // ---------------- Friends ----------------

    fun onQueryChange(text: String) {
        _state.value = _state.value.copy(
            query = text,
            results = if (text.trim().length < 2) emptyList() else _state.value.results,
            searching = false
        )
        if (text.trim().length >= 2) search(text)
    }

    fun search(text: String = _state.value.query) {
        val q = text.trim()
        if (q.length < 2) return
        viewModelScope.launch {
            _state.value = _state.value.copy(searching = true, friendsError = false)
            val found = runCatching { repo.searchStudents(q) }
            _state.value = _state.value.copy(
                results = found.getOrDefault(emptyList()),
                searching = false,
                friendsError = found.isFailure,
                friendsErrorText = messageOf(found)
            )
        }
    }

    fun loadFriends() {
        viewModelScope.launch {
            _state.value = _state.value.copy(friendsErrorText = null)
            refreshFriends()
        }
    }

    fun sendRequest(username: String) = action { repo.sendFriendRequest(username) }

    fun accept(id: Long) = action { repo.respondFriendRequest(id, true) }

    fun decline(id: Long) = action { repo.respondFriendRequest(id, false) }

    fun cancel(id: Long) = unitAction { repo.cancelFriendRequest(id) }

    fun unfriend(userId: String) = unitAction { repo.unfriend(userId) }

    fun block(userId: String) = unitAction { repo.blockUser(userId) }

    fun unblock(userId: String) = unitAction { repo.unblockUser(userId) }

    fun clearNotice() {
        _state.value = _state.value.copy(friendsNotice = null, friendsError = false)
    }

    private fun action(op: suspend () -> String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(friendsBusy = true, friendsError = false, friendsNotice = null)
            val result = runCatching { op() }
            _state.value = _state.value.copy(
                friendsBusy = false,
                friendsNotice = result.getOrNull(),
                friendsError = result.isFailure,
                friendsErrorText = messageOf(result)
            )
            if (result.isSuccess) refreshFriends()
        }
    }

    private fun unitAction(op: suspend () -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(friendsBusy = true, friendsError = false, friendsNotice = null)
            val result = runCatching { op() }
            _state.value = _state.value.copy(
                friendsBusy = false,
                friendsError = result.isFailure,
                friendsErrorText = messageOf(result)
            )
            if (result.isSuccess) refreshFriends()
        }
    }

    // ---------------- Chat ----------------

    fun openChat(friend: FriendRow) {
        _state.value = _state.value.copy(
            chatWith = friend,
            myId = repo.currentUserId(),
            thread = emptyList(),
            chatError = null
        )
        loadThread()
    }

    fun closeChat() {
        _state.value = _state.value.copy(
            chatWith = null,
            thread = emptyList(),
            chatError = null,
            chatSending = false
        )
    }

    fun refreshThread() = loadThread()

    private fun loadThread() {
        val friend = _state.value.chatWith ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(chatLoading = true, chatError = null)
            val result = runCatching { repo.chatThread(friend.id) }
            _state.value = _state.value.copy(
                thread = result.getOrDefault(_state.value.thread),
                chatLoading = false,
                chatError = result.exceptionOrNull()?.let { it.message ?: it::class.simpleName }
            )
        }
    }

    fun sendText(text: String) {
        val body = text.trim()
        if (body.isEmpty()) return
        val friend = _state.value.chatWith ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(chatSending = true, chatError = null)
            val result = runCatching { repo.sendChatMessage(friend.id, body) }
            _state.value = _state.value.copy(
                chatSending = false,
                chatError = result.exceptionOrNull()?.let { it.message ?: it::class.simpleName }
            )
            if (result.isSuccess) loadThread()
        }
    }

    /** Uploads the picked video, then posts it as a message. */
    fun sendVideo(bytes: ByteArray, extension: String) =
        sendAttachment(bytes, extension, "video", null)

    /**
     * Uploads one picked file (photo, video or document) and posts it.
     *
     * For a document the message body carries "name|bytes" so the bubble can
     * show the file name and size without a second request. chat_send() keeps
     * the body, so no schema change is needed.
     */
    fun sendAttachment(bytes: ByteArray, extension: String, kind: String, meta: String?) {
        val friend = _state.value.chatWith ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(chatSending = true, chatError = null)
            val result = runCatching {
                val url = repo.uploadChatMedia(bytes, extension)
                repo.sendChatMessage(friend.id, meta, url, kind)
            }
            _state.value = _state.value.copy(
                chatSending = false,
                chatError = result.exceptionOrNull()?.let { it.message ?: it::class.simpleName }
            )
            if (result.isSuccess) loadThread()
        }
    }

    /** Uploads a recorded voice clip; the body carries its length in seconds. */
    fun sendVoice(bytes: ByteArray, seconds: Int) {
        val friend = _state.value.chatWith ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(chatSending = true, chatError = null)
            val result = runCatching {
                val url = repo.uploadChatMedia(bytes, "m4a")
                repo.sendChatMessage(friend.id, seconds.toString(), url, "audio")
            }
            _state.value = _state.value.copy(
                chatSending = false,
                chatError = result.exceptionOrNull()?.let { it.message ?: it::class.simpleName }
            )
            if (result.isSuccess) loadThread()
        }
    }

    private suspend fun refreshFriends() {
        val friends = runCatching { repo.friends() }
        val requests = runCatching { repo.friendRequests() }
        val blocked = runCatching { repo.blockedUsers() }
        val failure = friends.exceptionOrNull()
            ?: requests.exceptionOrNull()
            ?: blocked.exceptionOrNull()
        _state.value = _state.value.copy(
            friends = friends.getOrDefault(_state.value.friends),
            incoming = requests.getOrDefault(emptyList()).filter { it.isIncoming },
            outgoing = requests.getOrDefault(emptyList()).filterNot { it.isIncoming },
            blocked = blocked.getOrDefault(_state.value.blocked),
            friendsLoaded = true,
            friendsError = failure != null,
            friendsErrorText = failure?.let { it.message ?: it::class.simpleName }
        )
    }

    private fun messageOf(result: Result<*>): String? =
        result.exceptionOrNull()?.let { it.message ?: it::class.simpleName }
}
