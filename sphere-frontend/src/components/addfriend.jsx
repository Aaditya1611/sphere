import { useState } from "react";
import { Search, UserPlus, Check, LoaderCircle } from "lucide-react";
import { addNewFriend, searchFriend } from "../modules/userService";
import { Avatar } from "./ui";
export default function AddFriend({ onFriendAdded, userData }) {
    const [email, setEmail] = useState("");
    const [result, setResult] = useState(null);
    const [message, setMessage] = useState("");
    const [busy, setBusy] = useState(false);
    const [added, setAdded] = useState(false);
    const search = async (e) => {
        e.preventDefault();
        setBusy(true);
        setMessage("");
        setResult(null);
        setAdded(false);
        try {
            const response = await searchFriend(email.trim());
            if (response.success) setResult(response.data);
            else
                setMessage(
                    response.status === 404
                        ? "No one found with that email. Double-check and try again."
                        : "Search is unavailable. Please try again."
                );
        } finally {
            setBusy(false);
        }
    };
    const add = async () => {
        if (Number(result.id) === Number(userData.id)) {
            setMessage("That’s you! Try a friend’s email address.");
            return;
        }
        setBusy(true);
        setMessage("");
        try {
            const response = await addNewFriend({
                friend: Number(result.id),
                userId: Number(userData.id),
            });
            if (response.success) {
                setAdded(true);
                onFriendAdded?.();
            } else
                setMessage(
                    response.status === 409
                        ? "This person is already added or blocked."
                        : "Couldn’t add this person. Please try again."
                );
        } finally {
            setBusy(false);
        }
    };
    return (
        <div className="modal-body">
            <span className="section-icon">
                <UserPlus />
            </span>
            <h3>Good company is one hello away.</h3>
            <p className="muted">Find someone on Sphere using their email address.</p>
            <form
                onSubmit={search}
                className="form-stack"
            >
                <label htmlFor="friend-email">Their email address</label>
                <div className="input-wrap">
                    <Search size={18} />
                    <input
                        autoComplete="off"
                        id="friend-email"
                        type="email"
                        required
                        placeholder="friend@example.com"
                        value={email}
                        onChange={(e) => setEmail(e.target.value)}
                    />
                </div>
                <button
                    className="button button-primary"
                    disabled={busy}
                >
                    {busy ? (
                        <LoaderCircle
                            size={18}
                            className="spin"
                        />
                    ) : (
                        <Search size={18} />
                    )}
                    Find a friend
                </button>
            </form>
            {result && (
                <div className="friend-result">
                    <Avatar user={result} />
                    <div>
                        <strong>{result.username || result.firstname || result.email}</strong>
                        <p className="muted">{added ? "Welcome to your circle." : result.email}</p>
                    </div>
                    <button
                        className="button button-secondary button-small"
                        disabled={busy || added}
                        onClick={add}
                    >
                        {added ? <Check size={17} /> : <UserPlus size={17} />}
                        {added ? "Added" : "Add"}
                    </button>
                </div>
            )}
            {message && (
                <p
                    className="notice"
                    role="status"
                >
                    {message}
                </p>
            )}
        </div>
    );
}
