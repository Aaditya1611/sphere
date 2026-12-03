import { useState, useEffect, useRef, useContext, useMemo, useCallback } from "react";
import { Link, useNavigate } from "react-router-dom";
import {
    Search,
    UserPlus,
    MessageCircle,
    Users,
    LogOut,
    CircleHelp,
    Plus,
    LockKeyhole,
    Sparkles,
    RefreshCw,
    Bot,
} from "lucide-react";
import Chatbox from "../components/chatbox";
import Chatbot from "../components/chatbot";
import UserProfile from "../components/userprofile";
import AddFriend from "../components/addfriend";
import { Brand, Avatar, IconButton, Modal } from "../components/ui";
import { getUserFriends, getUserData } from "../modules/userData";
import { getUserChats } from "../modules/userService";
import { connectWebSocket } from "../modules/webSocketService";
import { UserContext } from "../context/userContext";
import { decryptMessage, decryptPrivateKey } from "../modules/cryptoUtils";

export default function HomePage() {
    const { userData, setUserData } = useContext(UserContext);
    const userId = Number(userData?.id);
    const [friends, setFriends] = useState([]);
    const [selected, setSelected] = useState(null);
    const [botMessages, setBotMessages] = useState([]);
    const botSelected = selected === "chatbot";
    const [messages, setMessages] = useState([]);
    const [unread, setUnread] = useState({});
    const [query, setQuery] = useState("");
    const [filter, setFilter] = useState("all");
    const [modal, setModal] = useState(null);
    const [busy, setBusy] = useState(true);
    const [chatBusy, setChatBusy] = useState(false);
    const [error, setError] = useState("");
    const [chatError, setChatError] = useState("");
    const [chatRetry, setChatRetry] = useState(0);
    const cache = useRef({});
    const selectedRef = useRef(null);
    const navigate = useNavigate();
    const sessionPass = sessionStorage.getItem("sess_pass");
    const key = useMemo(
        () =>
            userData?.encryptedPrivateKey && sessionPass
                ? decryptPrivateKey(userData.encryptedPrivateKey, sessionPass)
                : null,
        [userData?.encryptedPrivateKey, sessionPass]
    );
    const decode = useCallback(
        (content, sender, type) => {
            if (!content) return "";
            if (type === "IMAGE" || type === "VIDEO") return content;
            try {
                const packet = JSON.parse(content);
                if (!packet || typeof packet !== "object" || (!packet.r && !packet.s))
                    return content;
                if (!key) return "Sign in again to unlock this message";
                return (
                    decryptMessage(Number(sender) === userId ? packet.s : packet.r, key) ||
                    "Unable to decrypt message"
                );
            } catch {
                // Older text messages used a single base64 ciphertext instead of a packet.
                if (key && /^[A-Za-z0-9+/]{100,}={0,2}$/.test(content))
                    return decryptMessage(content, key);
                return content;
            }
        },
        [key, userId]
    );
    const refreshFriends = useCallback(async () => {
        setBusy(true);
        setError("");
        try {
            const data = await getUserFriends(userId);
            setFriends(
                (Array.isArray(data) ? data : []).map((f) => ({
                    ...f,
                    lastMessage: decode(f.lastMessage, f.lastMessageSenderId),
                }))
            );
        } catch {
            setError("Couldn’t load your conversations. Please try again.");
        } finally {
            setBusy(false);
        }
    }, [userId, decode]);
    useEffect(() => {
        refreshFriends();
    }, [refreshFriends]);
    const refreshProfile = async () => {
        try {
            const data = await getUserData(userId);
            setUserData((prev) => ({ ...prev, ...data }));
        } catch {
            setError("Couldn’t refresh your profile. Please try again.");
        }
    };
    const preview = useCallback((content, timestamp, id) => {
        setFriends((prev) =>
            prev.map((f) =>
                Number(f.id) === Number(id)
                    ? { ...f, lastMessage: content, lastMsgTime: timestamp }
                    : f
            )
        );
    }, []);
    useEffect(() => {
        if (!userId) return;
        connectWebSocket(
            userId,
            (encrypted) => {
                const msg = {
                    ...encrypted,
                    content: decode(encrypted.content, encrypted.senderId, encrypted.type),
                };
                const partner =
                    Number(msg.senderId) === userId
                        ? Number(msg.recipientId)
                        : Number(msg.senderId);
                if (cache.current[partner])
                    cache.current[partner] = [...cache.current[partner], msg];
                if (partner === selectedRef.current) setMessages((prev) => [...prev, msg]);
                else setUnread((prev) => ({ ...prev, [partner]: (prev[partner] || 0) + 1 }));
                preview(msg.content, msg.timestamp, partner);
            },
            (receipt) => {
                const partner = Number(receipt.senderId);
                if (Number(receipt.recipientId) !== userId) return;
                const mark = (list) =>
                    list.map((m) => (Number(m.senderId) === userId ? { ...m, status: "READ" } : m));
                if (cache.current[partner]) cache.current[partner] = mark(cache.current[partner]);
                if (partner === selectedRef.current) setMessages(mark);
            }
        );
    }, [userId, decode, preview]);
    useEffect(() => {
        if (selected === null || selected === "chatbot") return;
        let cancelled = false;
        setChatError("");
        if (cache.current[selected]) {
            setMessages(cache.current[selected]);
            setChatBusy(false);
            return;
        }
        setMessages([]);
        setChatBusy(true);
        getUserChats(userId, selected, 0)
            .then((data) => {
                if (cancelled) return;
                // History pages arrive newest-first; display and cache oldest-first.
                const list = (Array.isArray(data) ? [...data].reverse() : []).map((m) => ({
                    ...m,
                    content: decode(m.content, m.senderId, m.type),
                }));
                cache.current[selected] = list;
                setMessages(list);
            })
            .catch(() => {
                if (!cancelled) setChatError("Couldn’t load this conversation.");
            })
            .finally(() => {
                if (!cancelled) setChatBusy(false);
            });
        return () => {
            cancelled = true;
        };
    }, [selected, userId, decode, chatRetry]);
    const choose = (id) => {
        selectedRef.current = Number(id);
        setSelected(Number(id));
        setUnread((prev) => ({ ...prev, [id]: 0 }));
    };
    const closeChat = () => {
        selectedRef.current = null;
        setSelected(null);
    };
    const activeFriend = friends.find((f) => Number(f.id) === selected);
    const visible = friends.filter(
        (f) =>
            `${f.firstname || ""} ${f.lastname || ""} ${f.email || ""}`
                .toLowerCase()
                .includes(query.toLowerCase()) &&
            (filter !== "unread" || unread[f.id] > 0)
    );
    const totalUnread = Object.values(unread).reduce((a, b) => a + b, 0);
    const setChatCache = (updater) => {
        cache.current = typeof updater === "function" ? updater(cache.current) : updater;
    };
    const logout = () => {
        localStorage.removeItem("token");
        sessionStorage.removeItem("sess_pass");
        setUserData(null);
        navigate("/");
    };
    return (
        <div className={`workspace ${activeFriend || botSelected ? "has-active-chat" : ""}`}>
            <nav
                className="nav-rail"
                aria-label="Main navigation"
            >
                <Brand compact />
                <div className="rail-main">
                    <IconButton
                        label="Conversations"
                        className="rail-active"
                        onClick={() => {
                            closeChat();
                            setFilter("all");
                        }}
                    >
                        <MessageCircle size={22} />
                    </IconButton>
                    <IconButton
                        label="Add a friend"
                        onClick={() => setModal("add")}
                    >
                        <Users size={22} />
                    </IconButton>
                </div>
                <div className="rail-bottom">
                    <Link
                        to="/helpme"
                        className="icon-button"
                        aria-label="Help"
                        title="Help"
                    >
                        <CircleHelp size={21} />
                    </Link>
                    <IconButton
                        label="Sign out"
                        onClick={logout}
                    >
                        <LogOut size={20} />
                    </IconButton>
                    <button
                        className="avatar-button"
                        aria-label="Open your profile"
                        onClick={() => setModal("profile")}
                    >
                        <Avatar user={userData} />
                    </button>
                </div>
            </nav>
            <aside className="conversation-panel">
                <header className="conversation-heading">
                    <div>
                        <div className="heading-line">
                            <h1>Messages</h1>
                            <span className="count-badge">{friends.length + 1}</span>
                        </div>
                    </div>
                    <IconButton
                        label="New conversation"
                        className="new-chat"
                        onClick={() => setModal("add")}
                    >
                        <Plus size={21} />
                    </IconButton>
                </header>
                <div className="conversation-tools">
                    <div className="input-wrap search-input">
                        <Search size={18} />
                        <input
                            aria-label="Search conversations"
                            placeholder="Search your conversations"
                            value={query}
                            onChange={(e) => setQuery(e.target.value)}
                        />
                    </div>
                    <div className="filter-tabs">
                        <button
                            className={filter === "all" ? "selected" : ""}
                            onClick={() => setFilter("all")}
                        >
                            All messages
                        </button>
                        <button
                            className={filter === "unread" ? "selected" : ""}
                            onClick={() => setFilter("unread")}
                        >
                            Unread {totalUnread > 0 && <span>{totalUnread}</span>}
                        </button>
                    </div>
                </div>
                <div className="conversation-list">
                    {filter === "all" && "sphere chatbot".includes(query.trim().toLowerCase()) && (
                        <button
                            className={`conversation-item ${botSelected ? "active" : ""}`}
                            onClick={() => {
                                selectedRef.current = null;
                                setSelected("chatbot");
                            }}
                        >
                            <span className="avatar avatar-0"><Bot size={24} /></span>
                            <div className="conversation-copy">
                                <div><strong>Sphere Chatbot</strong></div>
                                <div><p>{botMessages.at(-1)?.content || "Ask Sphere Chatbot anything"}</p></div>
                            </div>
                        </button>
                    )}
                    {busy ? (
                        <div
                            className="skeleton-list"
                            aria-label="Loading conversations"
                        >
                            {[0, 1, 2, 3].map((i) => (
                                <div
                                    className="skeleton"
                                    key={i}
                                />
                            ))}
                        </div>
                    ) : error ? (
                        <div className="list-empty">
                            <p role="alert">{error}</p>
                            <button
                                className="button button-secondary"
                                onClick={refreshFriends}
                            >
                                <RefreshCw size={16} />
                                Try again
                            </button>
                        </div>
                    ) : visible.length ? (
                        visible.map((f) => (
                            <button
                                key={f.id}
                                className={`conversation-item ${Number(f.id) === selected ? "active" : ""}`}
                                onClick={() => choose(f.id)}
                            >
                                <Avatar user={f} />
                                <div className="conversation-copy">
                                    <div>
                                        <strong>
                                            {[f.firstname, f.lastname].filter(Boolean).join(" ") ||
                                                f.email ||
                                                "Sphere user"}
                                        </strong>
                                        <time>
                                            {f.lastMsgTime
                                                ? new Date(f.lastMsgTime).toLocaleTimeString([], {
                                                      hour: "2-digit",
                                                      minute: "2-digit",
                                                  })
                                                : ""}
                                        </time>
                                    </div>
                                    <div>
                                        <p>{f.lastMessage || "Say hello. Start something good."}</p>
                                        {unread[f.id] > 0 && (
                                            <span className="unread-badge">{unread[f.id]}</span>
                                        )}
                                    </div>
                                </div>
                            </button>
                        ))
                    ) : (
                        <div className="list-empty">
                            <MessageCircle size={30} />
                            <h3>
                                {query || filter === "unread"
                                    ? "You’re all caught up."
                                    : "Your circle starts with one."}
                            </h3>
                            <p>
                                {query
                                    ? "Try a different name or email."
                                    : filter === "unread"
                                      ? "No unread conversations right now."
                                      : "Add a friend and make their day."}
                            </p>
                            {!query && filter === "all" && (
                                <button
                                    className="button button-secondary"
                                    onClick={() => setModal("add")}
                                >
                                    <UserPlus size={16} />
                                    Find a friend
                                </button>
                            )}
                        </div>
                    )}
                </div>
                <footer className="conversation-footer">
                    <LockKeyhole size={14} />
                    <span>A little space for your people.</span>
                </footer>
            </aside>
            <main className="chat-stage">
                <div style={{ display: botSelected ? "contents" : "none" }}>
                    <Chatbot
                        key={userId}
                        messages={botMessages}
                        setMessages={setBotMessages}
                        onBack={closeChat}
                        active={botSelected}
                    />
                </div>
                {botSelected ? null : activeFriend ? (
                    <Chatbox
                        key={activeFriend.id}
                        currentFriendIndex={friends.indexOf(activeFriend)}
                        userData={userData}
                        userFriends={friends}
                        chatMessages={messages}
                        setChatMessages={setMessages}
                        setChatCache={setChatCache}
                        updateFriendMsgPreview={preview}
                        onBack={closeChat}
                        loading={chatBusy}
                        loadError={chatError}
                        onRetry={() => setChatRetry((n) => n + 1)}
                        onUserBlocked={() => {
                            closeChat();
                            refreshFriends();
                        }}
                    />
                ) : (
                    <>
                        <header className="stage-header">
                            <Brand />
                            <span className="subtle-pill">
                                <Sparkles size={14} /> A space to be yourself
                            </span>
                        </header>
                        <div className="welcome">
                            <div className="welcome-orbit">
                                <div className="orbit" />
                                <div className="orbit orbit-two" />
                                <span className="welcome-icon">
                                    <MessageCircle
                                        size={50}
                                        strokeWidth={1.4}
                                    />
                                </span>
                                <span className="orbit-spark">
                                    <Sparkles size={21} />
                                </span>
                            </div>
                            <span className="eyebrow">LESS SCROLLING. MORE CONNECTING.</span>
                            <h2>
                                Good company.
                                <br />
                                <span>Great conversations.</span>
                            </h2>
                            <p>
                                Hey {userData?.firstname || userData?.username || "there"}, make
                                yourself at home.
                                <br />
                                Pick a conversation or bring someone into your circle.
                            </p>
                            <button
                                className="button button-primary"
                                onClick={() => setModal("add")}
                            >
                                <Plus size={18} />
                                Start a conversation
                            </button>
                            <div className="welcome-note">
                                <LockKeyhole size={14} /> Text messages encrypted between you and
                                your friends
                            </div>
                        </div>
                    </>
                )}
            </main>
            {modal === "add" && (
                <Modal
                    title="Grow your circle"
                    onClose={() => setModal(null)}
                >
                    <AddFriend
                        userData={userData}
                        onFriendAdded={refreshFriends}
                    />
                </Modal>
            )}
            {modal === "profile" && (
                <Modal
                    title="Your profile"
                    wide
                    onClose={() => setModal(null)}
                >
                    <UserProfile
                        userData={userData}
                        onBioUpdated={refreshProfile}
                        onNameUpdated={refreshProfile}
                        onProfilePicUpdated={refreshProfile}
                    />
                </Modal>
            )}
        </div>
    );
}
