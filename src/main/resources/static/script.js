// ==========================================
// AI CHATBOT - FRONTEND JAVASCRIPT
// ==========================================

// Current selected chat ID
var currentChat = null;

// DOM Elements
var chatList = document.getElementById("chatList");
var messagesBox = document.getElementById("messages");
var chatForm = document.getElementById("chatForm");
var messageInput = document.getElementById("messageInput");
var sendBtn = document.getElementById("sendBtn");
var sidebar = document.getElementById("sidebar");


// ==========================================
// API HELPER FUNCTION
// ==========================================

function callApi(url, options) {

    return fetch(url, options)
        .then(function (response) {

            return response.json().then(function (data) {

                if (!response.ok) {
                    throw new Error(
                        data.error || "Something went wrong"
                    );
                }

                return data;
            });

        });
}


// ==========================================
// MARKDOWN RENDERING
// ==========================================

function renderMarkdown(text) {

    // Check if Markdown libraries are available
    if (
        typeof marked === "undefined" ||
        typeof DOMPurify === "undefined"
    ) {
        return null;
    }

    try {

        // Convert Markdown into HTML
        var html = marked.parse(text);

        // Sanitize HTML for security
        return DOMPurify.sanitize(html);

    } catch (error) {

        console.error("Markdown rendering error:", error);

        return null;
    }
}


// ==========================================
// CHAT LIST
// ==========================================

function loadChats() {

    return callApi("/api/chats")
        .then(function (chats) {

            chatList.innerHTML = "";

            chats.forEach(function (chat) {

                var li = document.createElement("li");

                if (chat.id === currentChat) {
                    li.className = "active";
                }

                // Chat title
                var title = document.createElement("span");

                title.className = "title";
                title.textContent = chat.title;

                // Delete button
                var del = document.createElement("button");

                del.className = "delete";
                del.textContent = "x";

                del.onclick = function (e) {

                    e.stopPropagation();

                    deleteChat(chat.id);
                };

                li.appendChild(title);
                li.appendChild(del);

                // Open chat
                li.onclick = function () {

                    openChat(chat.id);

                    sidebar.classList.remove("open");
                };

                chatList.appendChild(li);

            });

        })
        .catch(function (error) {

            console.error("Unable to load chats:", error);

        });
}


// ==========================================
// CREATE NEW CHAT
// ==========================================

function createChat() {

    return callApi("/api/chats", {
        method: "POST"
    })
    .then(function (data) {

        return openChat(data.id);

    });
}


// ==========================================
// DELETE CHAT
// ==========================================

function deleteChat(id) {

    if (!confirm("Delete this chat?")) {
        return;
    }

    callApi("/api/chats/" + id, {
        method: "DELETE"
    })
    .then(function () {

        if (currentChat === id) {

            currentChat = null;

            messagesBox.innerHTML =
                '<p class="hint">Start a new chat or pick an old one from the left.</p>';
        }

        loadChats();

    })
    .catch(function (error) {

        alert("Unable to delete chat: " + error.message);

    });
}


// ==========================================
// ADD MESSAGE BUBBLE
// ==========================================

function addBubble(role, text) {

    // Remove initial hint
    var hint = messagesBox.querySelector(".hint");

    if (hint) {
        hint.remove();
    }

    var div = document.createElement("div");

    div.className = "bubble " + role;

    if (role === "model") {

        // Convert Markdown to HTML
        var formattedHTML = renderMarkdown(text);

        if (formattedHTML !== null) {

            div.innerHTML = formattedHTML;

        } else {

            // Fallback if Markdown libraries are unavailable
            div.textContent = text;

        }

    } else {

        // User and error messages remain plain text
        div.textContent = text;

    }

    messagesBox.appendChild(div);

    // Auto scroll to latest message
    messagesBox.scrollTop = messagesBox.scrollHeight;

    return div;
}


// ==========================================
// OPEN OLD CHAT
// ==========================================

function openChat(id) {

    currentChat = id;

    return callApi("/api/chats/" + id)
        .then(function (messages) {

            messagesBox.innerHTML = "";

            if (messages.length === 0) {

                messagesBox.innerHTML =
                    '<p class="hint">Say hi to start the chat.</p>';

            }

            messages.forEach(function (message) {

                addBubble(
                    message.role,
                    message.content
                );

            });

            return loadChats();

        })
        .catch(function (error) {

            addBubble("error", error.message);

        });
}


// ==========================================
// SEND MESSAGE
// ==========================================

function sendMessage(text) {

    if (currentChat === null) {
        return;
    }

    // Display user's message
    addBubble("user", text);

    // Display typing indicator
    var typing = addBubble("model typing", "Typing...");

    sendBtn.disabled = true;

    callApi(
        "/api/chats/" + currentChat + "/message",
        {
            method: "POST",

            headers: {
                "Content-Type": "application/json"
            },

            body: JSON.stringify({
                message: text
            })
        }
    )
    .then(function (data) {

        // Remove typing indicator
        typing.remove();

        // Display AI response
        addBubble("model", data.reply);

        // Refresh chat list
        loadChats();

    })
    .catch(function (error) {

        typing.remove();

        addBubble("error", error.message);

    })
    .then(function () {

        sendBtn.disabled = false;

        messageInput.focus();

    });
}


// ==========================================
// FORM SUBMISSION
// ==========================================

chatForm.addEventListener("submit", function (e) {

    e.preventDefault();

    var text = messageInput.value.trim();

    if (text === "") {
        return;
    }

    if (sendBtn.disabled) {
        return;
    }

    messageInput.value = "";

    // Create a chat if no chat is selected
    if (currentChat === null) {

        sendBtn.disabled = true;

        createChat()
            .then(function () {

                sendMessage(text);

            })
            .catch(function (error) {

                addBubble("error", error.message);

                sendBtn.disabled = false;

            });

    } else {

        sendMessage(text);

    }

});


// ==========================================
// NEW CHAT BUTTON
// ==========================================

document.getElementById("newChatBtn").onclick = function () {

    createChat();

    sidebar.classList.remove("open");

};


// ==========================================
// MOBILE MENU BUTTON
// ==========================================

document.getElementById("menuBtn").onclick = function () {

    sidebar.classList.toggle("open");

};


// ==========================================
// INITIAL LOAD
// ==========================================

loadChats();