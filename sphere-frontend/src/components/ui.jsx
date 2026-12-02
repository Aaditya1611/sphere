import { useContext, useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { Globe2, MessageCircle, X, LockKeyhole, Sparkles } from "lucide-react";
import  { API_URL } from "../modules/API_URL";
import { UserContext } from "../context/userContext";

export function Brand({ compact = false }) {
    const { userData } = useContext(UserContext);
    return (
        <Link
            to={userData ? "/homepage" : "/"}
            className="brand"
            aria-label="Sphere home"
        >
            <span className="brand-mark">
                <Globe2 size={28} />
                <MessageCircle
                    size={17}
                    className="brand-chat"
                />
            </span>
            {!compact && (
                <span>
                    sphere<span className="brand-period">.</span>
                </span>
            )}
        </Link>
    );
}

export function Avatar({ user, size = "", className = "" }) {
    const [failedUrl, setFailedUrl] = useState(null);
    const name =
        [user?.firstname, user?.lastname].filter(Boolean).join(" ") ||
        user?.username ||
        user?.email ||
        "Sphere";
    const url = user?.profilepicUrl;
    const color = [...name].reduce((sum, c) => sum + c.charCodeAt(0), 0) % 5;
    return (
        <span className={`avatar avatar-${color} ${size} ${className}`}>
            {url && failedUrl !== url ? (
                <img
                    src={url.startsWith("http") ? url : `${API_URL}${url}`}
                    alt={name}
                    onError={() => setFailedUrl(url)}
                />
            ) : (
                name
                    .split(/\s+/)
                    .slice(0, 2)
                    .map((n) => n[0])
                    .join("")
                    .toUpperCase()
            )}
        </span>
    );
}

export function IconButton({ label, children, className = "", ...props }) {
    return (
        <button
            type="button"
            className={`icon-button ${className}`}
            aria-label={label}
            title={label}
            {...props}
        >
            {children}
        </button>
    );
}

export function Modal({ title, onClose, children, wide = false }) {
    const ref = useRef(null);
    const closeRef = useRef(onClose);
    useEffect(() => {
        closeRef.current = onClose;
    }, [onClose]);
    useEffect(() => {
        const previous = document.activeElement;
        const node = ref.current;
        const focusable = () =>
            [
                ...node.querySelectorAll(
                    'button, a[href], input, textarea, select, [tabindex="0"]'
                ),
            ].filter((el) => !el.disabled && el.getClientRects().length);
        focusable()[0]?.focus();
        const onKey = (e) => {
            if (e.key === "Escape") closeRef.current();
            if (e.key === "Tab") {
                const items = focusable();
                const first = items[0],
                    last = items.at(-1);
                if (e.shiftKey && document.activeElement === first) {
                    e.preventDefault();
                    last?.focus();
                }
                if (!e.shiftKey && document.activeElement === last) {
                    e.preventDefault();
                    first?.focus();
                }
            }
        };
        node.addEventListener("keydown", onKey);
        return () => {
            node.removeEventListener("keydown", onKey);
            previous?.focus();
        };
    }, []);
    return (
        <div
            className="modal-backdrop"
            onMouseDown={(e) => {
                if (e.target === e.currentTarget) onClose();
            }}
        >
            <section
                ref={ref}
                role="dialog"
                aria-modal="true"
                aria-label={title}
                className={`modal ${wide ? "modal-wide" : ""}`}
            >
                <header className="modal-header">
                    <h2>{title}</h2>
                    <IconButton
                        label="Close dialog"
                        onClick={onClose}
                    >
                        <X size={20} />
                    </IconButton>
                </header>
                {children}
            </section>
        </div>
    );
}

export function AuthLayout({ children, signup = false }) {
    return (
        <div className="auth-page">
            <header className="auth-nav">
                <Brand />
                <div>
                    <span>{signup ? "Already part of the circle?" : "New around here?"}</span>
                    <Link
                        className="button button-secondary button-small"
                        to={signup ? "/" : "/signup"}
                    >
                        {signup ? "Sign in" : "Create an account"}
                    </Link>
                </div>
            </header>
            <main className="auth-grid">
                <section className="auth-story">
                    <span className="eyebrow">
                        <span className="tiny-line" /> YOUR PEOPLE. YOUR SPACE.
                    </span>
                    <h1>
                        A little closer.
                        <br />A lot more <em>connected.</em>
                    </h1>
                    <p>
                        Big ideas, everyday moments, and everything in between. Make room for real
                        conversations.
                    </p>
                    <div
                        className="conversation-art"
                        aria-hidden="true"
                    >
                        <div className="orbit orbit-one" />
                        <div className="orbit orbit-two" />
                        <div className="art-globe">
                            <Globe2 strokeWidth={0.65} />
                        </div>
                        <div className="art-message art-first">
                            <span className="art-avatar">J</span>
                            <div>
                                <strong>Jamie</strong>
                                <p>Same time, same place? ☕</p>
                            </div>
                            <span className="art-time">now</span>
                        </div>
                        <div className="art-message art-second">
                            <p>Wouldn’t miss it.</p>
                            <span>✓✓</span>
                        </div>
                        <div className="art-note">
                            <Sparkles size={16} /> Good conversations start here.
                        </div>
                    </div>
                    <div className="auth-trust">
                        <LockKeyhole size={15} />
                        <span>Your conversations, in your circle.</span>
                    </div>
                </section>
                <section className="auth-form-wrap">{children}</section>
            </main>
            <footer className="auth-footer">
                <span>© {new Date().getFullYear()} Sphere</span>
                <Link to="/helpme">A little help?</Link>
                <span>Made for meaningful connections</span>
            </footer>
        </div>
    );
}
