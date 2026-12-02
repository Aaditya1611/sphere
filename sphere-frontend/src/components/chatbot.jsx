import { useEffect, useRef, useState } from "react";
import { Bot, ChevronLeft, Send } from "lucide-react";
import { IconButton } from "./ui";

// Local preview only. Connect the send handler to the chatbot API when available.
// History stays in the home page state and is cleared when that page is unmounted.
export default function Chatbot({ messages, setMessages, onBack }) {
    const [draft, setDraft] = useState("");
    const bottom = useRef(null);
    useEffect(() => {
        bottom.current?.scrollIntoView({ block: "nearest" });
    }, [messages]);

    const send = (event) => {
        event.preventDefault();
        const content = draft.trim();
        if (!content) return;
        setMessages((previous) => [...previous, {
            id: crypto.randomUUID(),
            role: "user",
            content,
            timestamp: new Date().toISOString(),
        }]);
        setDraft("");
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
                        <span>Replies coming soon</span>
                    </div>
                </header>
                <div className="message-canvas" role="log" aria-label="Chatbot messages" aria-live="polite">
                    <div className="privacy-note">
                        Chatbot preview: messages stay here until you leave or refresh. Replies are not available yet.
                    </div>
                    {messages.length === 0 && (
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
                                        <span>Preview only</span>
                                    </div>
                                </div>
                            </div>
                        </div>
                    ))}
                    <div ref={bottom} />
                </div>
                <div className="composer-area">
                    <form className="composer" onSubmit={send}>
                        <textarea
                            rows={1}
                            aria-label="Message Sphere Chatbot"
                            placeholder="Message Sphere Chatbot…"
                            value={draft}
                            onChange={(event) => setDraft(event.target.value)}
                            onKeyDown={(event) => {
                                if (event.key === "Enter" && !event.shiftKey && !event.nativeEvent.isComposing) send(event);
                            }}
                        />
                        <button className="send-button" type="submit" aria-label="Send message" disabled={!draft.trim()}>
                            <Send size={19} />
                        </button>
                    </form>
                    <div className="composer-hint"><span>Replies coming soon</span><span>Enter to send · Shift + Enter for a new line</span></div>
                </div>
            </section>
        </div>
    );
}
