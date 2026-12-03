import { useEffect, useRef, useState } from "react";
import { Bot, ChevronLeft, Send } from "lucide-react";
import { IconButton } from "./ui";
import { getChatbotMessages, sendChatbotMessage } from "../modules/chatbotService";

export default function Chatbot({ messages, setMessages, onBack, active }) {
    const [draft, setDraft] = useState("");
    const [loading, setLoading] = useState(true);
    const [sending, setSending] = useState(false);
    const [error, setError] = useState("");
    const [loaded, setLoaded] = useState(false);
    const [configured, setConfigured] = useState(false);
    const [hasMore, setHasMore] = useState(false);
    const [reload, setReload] = useState(0);
    const pending = useRef(null);
    const sendingRef = useRef(false);
    const last = messages.at(-1)?.id;
    const bottom = useRef(null);
    useEffect(() => {
        if (active) bottom.current?.scrollIntoView({ block: "nearest" });
    }, [last, active, sending]);
    useEffect(() => {
        const controller = new AbortController();
        setLoading(true);
        setError("");
        getChatbotMessages(undefined, controller.signal)
            .then((data) => {
                if (controller.signal.aborted) return;
                setMessages(data.messages);
                setHasMore(data.hasMore);
                setConfigured(data.configured);
                setLoaded(true);
            })
            .catch(() => {
                if (!controller.signal.aborted) setError("Could not load your chatbot history. Please retry.");
            })
            .finally(() => { if (!controller.signal.aborted) setLoading(false); });
        return () => controller.abort();
    }, [reload, setMessages]);

    const loadOlder = async () => {
        setLoading(true);
        setError("");
        try {
            const data = await getChatbotMessages(messages[0]?.id);
            setMessages((previous) => [...data.messages, ...previous]);
            setHasMore(data.hasMore);
        } catch {
            setError("Could not load older messages. Please try again.");
        } finally { setLoading(false); }
    };

    const send = async (event) => {
        event.preventDefault();
        const content = draft.trim();
        if (!content || sendingRef.current || !loaded || !configured) return;
        sendingRef.current = true;
        setSending(true);
        setError("");
        // Keep the same ID on retries so a lost response cannot duplicate a saved turn.
        if (pending.current?.content !== content) pending.current = { requestId: crypto.randomUUID(), content };
        try {
            const result = await sendChatbotMessage(pending.current.requestId, content);
            setMessages((previous) => {
                const ids = new Set(previous.map((message) => message.id));
                return [...previous, ...result.filter((message) => !ids.has(message.id))];
            });
            pending.current = null;
            setDraft("");
        } catch (failure) {
            setError(failure.response?.data?.message || "Could not send your message. Your draft is kept; please retry.");
        } finally {
            sendingRef.current = false;
            setSending(false);
        }
    };

    return (
        <div className="chat-layout">
            <section className="chat-main" aria-label="Sphere Chatbot conversation">
                <header className="chat-header">
                    <IconButton label="Back to conversations" className="mobile-back" onClick={onBack}>
                        <ChevronLeft size={22} />
                    </IconButton>
                    <span className="avatar avatar-0"><Bot size={24} /></span>
                    <div className="chat-person">
                        <h2>Sphere Chatbot</h2>
                        <span>{sending ? "Thinking…" : "AI assistant · Powered by Gemini"}</span>
                    </div>
                </header>
                <div className="message-canvas" role="log" aria-label="Chatbot messages" aria-live="polite">
                    <div className="privacy-note">
                        Chats are saved to your account and sent to Google Gemini for replies.
                        Google's free tier may use them to improve its products. AI can make mistakes.
                    </div>
                    {loading && <p role="status" className="privacy-note">Loading messages…</p>}
                    {hasMore && <button className="button button-secondary" onClick={loadOlder} disabled={loading || sending}>Load older messages</button>}
                    {loaded && !configured && <div className="notice" role="status">Chatbot setup is pending. The administrator needs to configure the AI key. <button className="button button-secondary" onClick={() => setReload((value) => value + 1)} disabled={loading}>Check again</button></div>}
                    {loaded && messages.length === 0 && (
                        <div className="chat-empty">
                            <span className="section-icon"><Bot size={25} /></span>
                            <h3>Meet Sphere Chatbot</h3>
                            <p>A space for your questions and ideas. Try writing a message below.</p>
                        </div>
                    )}
                    {messages.map((message) => (
                        <div className="message-entry" key={message.id}>
                            <div className={`message-row ${message.role === "user" ? "outgoing" : ""}`}>
                                <div className="message-bubble">
                                    <p>{message.content}</p>
                                    <div className="message-meta">
                                        <time>{new Date(message.timestamp).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })}</time>
                                        <span>{message.role === "assistant" ? "Sphere AI" : "You"}</span>
                                    </div>
                                </div>
                            </div>
                        </div>
                    ))}
                    {sending && <p className="privacy-note" role="status">Sphere is thinking…</p>}
                    <div ref={bottom} />
                </div>
                <div className="composer-area">
                    {error && <div className="notice notice-error" role="alert">{error}
                        {!loaded && <button className="button button-secondary" onClick={() => setReload((value) => value + 1)} disabled={loading}>Retry loading</button>}
                    </div>}
                    <form className="composer" onSubmit={send}>
                        <textarea
                            rows={1}
                            maxLength={4000}
                            disabled={sending || !loaded || !configured}
                            aria-label="Message Sphere Chatbot"
                            placeholder="Message Sphere Chatbot…"
                            value={draft}
                            onChange={(event) => setDraft(event.target.value)}
                            onKeyDown={(event) => {
                                if (event.key === "Enter" && !event.shiftKey && !event.nativeEvent.isComposing) send(event);
                            }}
                        />
                        <button className="send-button" type="submit" aria-label="Send message" disabled={!draft.trim() || sending || !loaded || !configured}>
                            <Send size={19} />
                        </button>
                    </form>
                    <div className="composer-hint"><span>{draft.length}/4000</span><span>Enter to send · Shift + Enter for a new line</span></div>
                </div>
            </section>
        </div>
    );
}
