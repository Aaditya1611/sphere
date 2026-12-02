import { useState } from "react";
import { Link } from "react-router-dom";
import { Search, MessageCircle, Users, ShieldCheck, ChevronDown } from "lucide-react";
import { Brand } from "../components/ui";
const questions = [
    [
        "What is Sphere?",
        "Sphere is a place for real-time conversations with friends, right in your browser. Add your people, send a message, and share the moments that matter.",
    ],
    [
        "How do I find a friend?",
        "Open Messages and select the plus button. Enter the email address your friend used to join Sphere, search, then select Add. Your new conversation will appear in the list.",
    ],
    [
        "How do I send photos or videos?",
        "Open a conversation and select the paperclip beside the message field. Choose a photo or video from your device. Keep the conversation open while the upload finishes.",
    ],
    [
        "Are my messages encrypted?",
        "Sphere encrypts text messages using your and your friend’s public keys. Your password unlocks your private key when you sign in. Uploaded photos and videos do not use the same text-message encryption.",
    ],
    [
        "Can I use Sphere on my phone?",
        "Yes. Open Sphere in your mobile browser. Tap a conversation to open it and use the back button in the chat header to return to your messages.",
    ],
    [
        "How do I edit my profile?",
        "Select your avatar or the settings icon in the navigation bar. You can change your photo, name, and bio, or manage blocked people.",
    ],
    [
        "How do I block or unblock someone?",
        "Open conversation details using the info icon, select Block this person, and confirm. To unblock them, open your profile and choose Blocked people. Add them as a friend again to resume chatting.",
    ],
    [
        "I forgot my password. What can I do?",
        "Automated password recovery is not available yet. Your password also unlocks your encrypted messages, so keep it safe.",
    ],
];
export default function HelpMe() {
    const [query, setQuery] = useState("");
    const visible = questions.filter((q) =>
        q.join(" ").toLowerCase().includes(query.toLowerCase())
    );
    return (
        <div className="help-page">
            <header className="auth-nav">
                <Brand />
                <Link
                    className="button button-secondary button-small"
                    to="/homepage"
                >
                    Back to Sphere
                </Link>
            </header>
            <main className="help-main">
                <span className="section-icon">
                    <MessageCircle />
                </span>
                <span className="eyebrow">A LITTLE GUIDANCE GOES A LONG WAY</span>
                <h1>Hey, how can we help?</h1>
                <p className="muted">Find your feet. Find your people. We’ll help with the rest.</p>
                <div className="input-wrap help-search">
                    <Search size={20} />
                    <input
                        aria-label="Search help articles"
                        placeholder="Search for an answer…"
                        value={query}
                        onChange={(e) => setQuery(e.target.value)}
                    />
                </div>
                <div className="help-topics">
                    <span>
                        <MessageCircle size={18} />
                        Conversations
                    </span>
                    <span>
                        <Users size={18} />
                        Your circle
                    </span>
                    <span>
                        <ShieldCheck size={18} />
                        Privacy & account
                    </span>
                </div>
                <section
                    className="faq-list"
                    aria-label="Frequently asked questions"
                >
                    {visible.map(([question, answer]) => (
                        <details key={question}>
                            <summary>
                                {question}
                                <ChevronDown size={18} />
                            </summary>
                            <p>{answer}</p>
                        </details>
                    ))}
                    {!visible.length && (
                        <div className="list-empty">
                            <Search />
                            <h3>No answers found.</h3>
                            <p>Try searching for friends, photos, or profile.</p>
                        </div>
                    )}
                </section>
            </main>
            <footer className="auth-footer">
                <Brand />
                <span>A little closer. A lot more connected.</span>
            </footer>
        </div>
    );
}
