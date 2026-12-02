import { useState, useRef, useEffect, lazy, Suspense } from "react";
import {
    Search,
    Smile,
    Paperclip,
    Send,
    Info,
    Ban,
    Trash2,
    X,
    ChevronLeft,
    LockKeyhole,
    Check,
    CheckCheck,
    ImagePlus,
    LoaderCircle,
    MessageCircle,
} from "lucide-react";
const EmojiPicker = lazy(() => import("emoji-picker-react"));
import { sendPrivateMessage, sendReadReciepts } from "../modules/webSocketService";
import { blockUsers, deleteUserChats, uploadMedia } from "../modules/userService";
import  { API_URL } from "../modules/API_URL";
import { encryptMessage } from "../modules/cryptoUtils";
import { Avatar, IconButton, Modal } from "./ui";

export default function Chatbox({
    currentFriendIndex,
    userData,
    onUserBlocked,
    userFriends,
    chatMessages,
    setChatMessages,
    setChatCache,
    updateFriendMsgPreview,
    onBack,
    loading,
    loadError,
    onRetry,
}) {
    const friend = userFriends[currentFriendIndex];
    const userId = Number(userData.id);
    const [details, setDetails] = useState(false);
    const [searchOpen, setSearchOpen] = useState(false);
    const [search, setSearch] = useState("");
    const [emoji, setEmoji] = useState(false);
    const [draft, setDraft] = useState("");
    const [image, setImage] = useState(null);
    const [confirm, setConfirm] = useState(null);
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState("");
    const bottom = useRef(null);
    const input = useRef(null);
    const file = useRef(null);
    const emojiRef = useRef(null);
    const name =
        [friend.firstname, friend.lastname].filter(Boolean).join(" ") ||
        friend.email ||
        "Sphere user";
    useEffect(() => {
        bottom.current?.scrollIntoView({
            behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches
                ? "instant"
                : "smooth",
        });
        const last = chatMessages.at(-1);
        if (last && Number(last.senderId) === Number(friend.id) && last.status === "SENT")
            sendReadReciepts({ senderId: userId, recipientId: friend.id });
    }, [chatMessages, friend.id, userId]);
    useEffect(() => {
        if (input.current) {
            input.current.style.height = "auto";
            input.current.style.height = `${Math.min(input.current.scrollHeight, 130)}px`;
        }
    }, [draft]);
    useEffect(() => {
        if (!emoji) return;
        const close = (e) => {
            if (!emojiRef.current?.contains(e.target)) setEmoji(false);
        };
        const key = (e) => {
            if (e.key === "Escape") setEmoji(false);
        };
        document.addEventListener("mousedown", close);
        document.addEventListener("keydown", key);
        return () => {
            document.removeEventListener("mousedown", close);
            document.removeEventListener("keydown", key);
        };
    }, [emoji]);
    const append = (msg) => {
        setChatMessages((prev) => [...prev, msg]);
        setChatCache((prev) => ({ ...prev, [friend.id]: [...(prev[friend.id] || []), msg] }));
        updateFriendMsgPreview(msg.content, msg.timestamp, friend.id);
    };
    const baseMessage = () => ({
        senderId: userId,
        senderName: userData.firstname,
        recipientId: friend.id,
        recipientName: friend.firstname,
        timestamp: new Date().toISOString(),
        status: "SENT",
    });
    const send = (e) => {
        e?.preventDefault();
        if (!draft.trim()) return;
        setError("");
        try {
            const r = encryptMessage(draft, friend.publicKey),
                s = encryptMessage(draft, userData.publicKey);
            if (!r || !s) {
                setError("Couldn’t encrypt this message. Please sign in again.");
                return;
            }
            const msg = baseMessage();
            if (sendPrivateMessage({ ...msg, content: JSON.stringify({ r, s }) }) === false) {
                setError("You’re not connected. Please try sending again shortly.");
                return;
            }
            append({ ...msg, content: draft });
            setDraft("");
            setEmoji(false);
            input.current?.focus();
        } catch {
            setError("Couldn’t send this message. Please try again.");
        }
    };
    const upload = async (e) => {
        const selected = e.target.files?.[0];
        if (!selected) return;
        setBusy(true);
        setError("");
        try {
            const url = await uploadMedia(selected);
            if (!url) throw new Error();
            const type = selected.type.startsWith("video") ? "VIDEO" : "IMAGE";
            const msg = {
                ...baseMessage(),
                type,
                mediaUrl: url,
                content: type === "IMAGE" ? "Sent a photo" : "Sent a video",
            };
            if (sendPrivateMessage(msg) === false) {
                setError("You’re not connected. Please attach the file again when connected.");
                return;
            }
            append(msg);
        } catch {
            setError("Upload failed. Please try again.");
        } finally {
            setBusy(false);
            e.target.value = "";
        }
    };
    const performAction = async () => {
        setBusy(true);
        setError("");
        try {
            const result =
                confirm === "block"
                    ? await blockUsers({ blockedUser: friend.id, userId })
                    : await deleteUserChats({ senderId: userId, recipientId: friend.id });
            if (!result.success) {
                setError("Couldn’t complete that action. Please try again.");
                return;
            }
            if (confirm === "block") onUserBlocked();
            else {
                setChatMessages([]);
                setChatCache((prev) => ({ ...prev, [friend.id]: [] }));
                updateFriendMsgPreview("", null, friend.id);
            }
            setConfirm(null);
        } finally {
            setBusy(false);
        }
    };
    const mediaUrl = (url) => (url?.startsWith("http") ? url : `${API_URL}${url}`);
    const visible = chatMessages.filter(
        (m) =>
            !search ||
            String(m.content || "")
                .toLowerCase()
                .includes(search.toLowerCase())
    );
    const media = chatMessages.filter((m) => m.type === "IMAGE" || m.type === "VIDEO");
    return (
        <div className="chat-layout">
            <section className="chat-main">
                <header className="chat-header">
                    <IconButton
                        label="Back to conversations"
                        className="mobile-back"
                        onClick={onBack}
                    >
                        <ChevronLeft size={22} />
                    </IconButton>
                    <Avatar user={friend} />
                    <div className="chat-person">
                        <h2>{name}</h2>
                        <span>
                            <LockKeyhole size={12} /> Your private conversation
                        </span>
                    </div>
                    <div className="chat-actions">
                        <IconButton
                            label="Search messages"
                            className={searchOpen ? "is-active" : ""}
                            onClick={() => {
                                setSearchOpen(!searchOpen);
                                setSearch("");
                            }}
                        >
                            <Search size={20} />
                        </IconButton>
                        <IconButton
                            label="Conversation details"
                            className={details ? "is-active" : ""}
                            onClick={() => setDetails(!details)}
                        >
                            <Info size={20} />
                        </IconButton>
                    </div>
                </header>
                {searchOpen && (
                    <div className="chat-search">
                        <Search size={18} />
                        <input
                            autoFocus
                            aria-label="Search messages"
                            placeholder="Find something in this conversation…"
                            value={search}
                            onChange={(e) => setSearch(e.target.value)}
                        />
                        <span>{search ? `${visible.length} found` : ""}</span>
                        <IconButton
                            label="Close search"
                            onClick={() => {
                                setSearchOpen(false);
                                setSearch("");
                            }}
                        >
                            <X size={18} />
                        </IconButton>
                    </div>
                )}
                <div className="message-canvas">
                    <div className="privacy-note">
                        <LockKeyhole size={13} /> A conversation just between you two.
                    </div>
                    {loading ? (
                        <div className="chat-empty">
                            <LoaderCircle className="spin" />
                            <p>Getting your conversation ready…</p>
                        </div>
                    ) : loadError ? (
                        <div className="chat-empty">
                            <p role="alert">{loadError}</p>
                            <button
                                className="button button-secondary"
                                onClick={onRetry}
                            >
                                Try again
                            </button>
                        </div>
                    ) : visible.length === 0 ? (
                        <div className="chat-empty">
                            <span className="section-icon">
                                <MessageCircle size={25} />
                            </span>
                            <h3>
                                {search
                                    ? "No messages found"
                                    : "Every friendship starts with hello."}
                            </h3>
                            <p>
                                {search
                                    ? "Try another word or clear your search."
                                    : `Send ${friend.firstname || "your friend"} a little something.`}
                            </p>
                        </div>
                    ) : (
                        visible.map((msg, i) => {
                            const mine = Number(msg.senderId) === userId;
                            const date = msg.timestamp
                                ? new Date(msg.timestamp).toLocaleDateString([], {
                                      month: "long",
                                      day: "numeric",
                                  })
                                : "";
                            const previousDate = visible[i - 1]?.timestamp
                                ? new Date(visible[i - 1].timestamp).toLocaleDateString([], {
                                      month: "long",
                                      day: "numeric",
                                  })
                                : "";
                            return (
                                <div
                                    key={msg.id || `${msg.timestamp}-${i}`}
                                    className="message-entry"
                                >
                                    {date !== previousDate && (
                                        <div className="date-divider">
                                            <span>{date}</span>
                                        </div>
                                    )}
                                    <div
                                        className={`message-row ${mine ? "outgoing" : "incoming"}`}
                                    >
                                        {!mine && (
                                            <Avatar
                                                user={friend}
                                                size="avatar-small"
                                            />
                                        )}
                                        <div className="message-bubble">
                                            {msg.type === "IMAGE" ? (
                                                <button
                                                    className="media-button"
                                                    onClick={() => setImage(mediaUrl(msg.mediaUrl))}
                                                >
                                                    <img
                                                        src={mediaUrl(msg.mediaUrl)}
                                                        alt="Shared photo"
                                                        loading="lazy"
                                                    />
                                                </button>
                                            ) : msg.type === "VIDEO" ? (
                                                <video
                                                    src={mediaUrl(msg.mediaUrl)}
                                                    controls
                                                    preload="metadata"
                                                />
                                            ) : (
                                                <p>{msg.content}</p>
                                            )}
                                            <div className="message-meta">
                                                <time>
                                                    {msg.timestamp
                                                        ? new Date(
                                                              msg.timestamp
                                                          ).toLocaleTimeString([], {
                                                              hour: "2-digit",
                                                              minute: "2-digit",
                                                          })
                                                        : ""}
                                                </time>
                                                {mine && (
                                                    <span
                                                        aria-label={
                                                            msg.status === "READ" ? "Read" : "Sent"
                                                        }
                                                    >
                                                        {msg.status === "READ" ? (
                                                            <CheckCheck size={15} />
                                                        ) : (
                                                            <Check size={15} />
                                                        )}
                                                    </span>
                                                )}
                                            </div>
                                        </div>
                                    </div>
                                </div>
                            );
                        })
                    )}
                    <div ref={bottom} />
                </div>
                <div className="composer-area">
                    {error && (
                        <div
                            role="alert"
                            className="notice notice-error"
                        >
                            {error}
                            <IconButton
                                label="Dismiss error"
                                onClick={() => setError("")}
                            >
                                <X size={16} />
                            </IconButton>
                        </div>
                    )}
                    <form
                        className="composer"
                        onSubmit={send}
                    >
                        <IconButton
                            label="Attach photo or video"
                            disabled={busy}
                            onClick={() => file.current?.click()}
                        >
                            {busy ? (
                                <LoaderCircle
                                    className="spin"
                                    size={21}
                                />
                            ) : (
                                <Paperclip size={21} />
                            )}
                        </IconButton>
                        <input
                            hidden
                            ref={file}
                            type="file"
                            accept="image/*,video/*"
                            onChange={upload}
                        />
                        <textarea
                            ref={input}
                            rows={1}
                            aria-label="Message"
                            placeholder={`Message ${friend.firstname || "your friend"}…`}
                            value={draft}
                            onChange={(e) => setDraft(e.target.value)}
                            onKeyDown={(e) => {
                                if (e.key === "Enter" && !e.shiftKey && !e.nativeEvent.isComposing)
                                    send(e);
                            }}
                        />
                        <div
                            ref={emojiRef}
                            className="emoji-control"
                        >
                            <IconButton
                                label="Choose emoji"
                                className={emoji ? "is-active" : ""}
                                onClick={() => setEmoji(!emoji)}
                            >
                                <Smile size={21} />
                            </IconButton>
                            {emoji && (
                                <div className="emoji-popover">
                                    <Suspense
                                        fallback={<div className="notice">Loading emoji...</div>}
                                    >
                                        <EmojiPicker
                                            theme="dark"
                                            width="100%"
                                            height={360}
                                            onEmojiClick={(item) =>
                                                setDraft((prev) => prev + item.emoji)
                                            }
                                        />
                                    </Suspense>
                                </div>
                            )}
                        </div>
                        <button
                            className="send-button"
                            type="submit"
                            aria-label="Send message"
                            disabled={!draft.trim() || busy}
                        >
                            <Send size={19} />
                        </button>
                    </form>
                    <div className="composer-hint">
                        <span>Make someone’s day. Say hello.</span>
                        <span>Enter to send · Shift + Enter for a new line</span>
                    </div>
                </div>
            </section>
            {details && (
                <aside className="details-panel">
                    <header>
                        <span>Conversation details</span>
                        <IconButton
                            label="Close details"
                            onClick={() => setDetails(false)}
                        >
                            <X size={19} />
                        </IconButton>
                    </header>
                    <div className="details-person">
                        <Avatar
                            user={friend}
                            size="avatar-large"
                        />
                        <h3>{name}</h3>
                        <p>{friend.email}</p>
                    </div>
                    <div className="details-section">
                        <span className="eyebrow">ABOUT</span>
                        <p>{friend.bio || "A little mystery. No bio just yet."}</p>
                    </div>
                    <div className="details-section">
                        <span className="eyebrow">SHARED IN THIS CONVERSATION</span>
                        <p className="media-count">
                            <ImagePlus size={17} />
                            {media.length} photos & videos loaded
                        </p>
                        <div className="media-grid">
                            {media
                                .filter((m) => m.type === "IMAGE")
                                .map((m, i) => (
                                    <button
                                        key={m.id || i}
                                        onClick={() => setImage(mediaUrl(m.mediaUrl))}
                                    >
                                        <img
                                            alt="Shared photo"
                                            src={mediaUrl(m.mediaUrl)}
                                        />
                                    </button>
                                ))}
                        </div>
                    </div>
                    <div className="details-section danger-actions">
                        <button onClick={() => setConfirm("delete")}>
                            <Trash2 size={17} />
                            Delete chat history
                        </button>
                        <button onClick={() => setConfirm("block")}>
                            <Ban size={17} />
                            Block this person
                        </button>
                    </div>
                </aside>
            )}
            {confirm && (
                <Modal
                    title={confirm === "block" ? "Block this person?" : "Delete chat history?"}
                    onClose={() => setConfirm(null)}
                >
                    <div className="modal-body">
                        <p className="muted">
                            {confirm === "block"
                                ? "This person will be removed from your friends. You can unblock them in your profile."
                                : "This removes the conversation history. This action cannot be undone."}
                        </p>
                        <div className="button-row">
                            <button
                                className="button button-secondary"
                                onClick={() => setConfirm(null)}
                            >
                                Cancel
                            </button>
                            <button
                                className="button button-danger"
                                disabled={busy}
                                onClick={performAction}
                            >
                                {busy
                                    ? "Please wait…"
                                    : confirm === "block"
                                      ? "Block person"
                                      : "Delete history"}
                            </button>
                        </div>
                        {error && (
                            <p
                                role="alert"
                                className="notice notice-error"
                            >
                                {error}
                            </p>
                        )}
                    </div>
                </Modal>
            )}
            {image && (
                <Modal
                    title="Shared photo"
                    wide
                    onClose={() => setImage(null)}
                >
                    <img
                        className="image-preview"
                        src={image}
                        alt="Shared photo, full size"
                    />
                </Modal>
            )}
        </div>
    );
}
