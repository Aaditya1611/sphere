import { Link, useNavigate } from "react-router-dom";
import { useState, useContext } from "react";
import { Eye, EyeOff, UserRound, LockKeyhole, LoaderCircle, MessageCircle } from "lucide-react";
import ForgotPassword from "./forgotpasswd";
import { login } from "../modules/validateUser";
import { UserContext } from "../context/userContext";
import { AuthLayout, IconButton } from "../components/ui";

export default function Login() {
    const [forgot, setForgot] = useState(false);
    const [visible, setVisible] = useState(false);
    const [busy, setBusy] = useState(false);
    const [form, setForm] = useState({ username: "", password: "" });
    const [error, setError] = useState("");
    const { setUserData } = useContext(UserContext);
    const navigate = useNavigate();
    const submit = async (e) => {
        e.preventDefault();
        setBusy(true);
        setError("");
        try {
            const response = await login(form);
            if (!response.success) {
                setError(
                    response.errorMsg || "Unable to sign in. Check your details and try again."
                );
                return;
            }
            sessionStorage.setItem("sess_pass", form.password);
            setUserData(response.data);
            localStorage.setItem("token", response.data.token);
            navigate("/homepage");
        } catch {
            setError("Unable to connect. Please try again.");
        } finally {
            setBusy(false);
        }
    };
    return (
        <AuthLayout>
            <div className="auth-card">
                <span className="section-icon">
                    <MessageCircle size={23} />
                </span>
                <span className="eyebrow">BACK IN YOUR CIRCLE</span>
                <h2>Welcome back.</h2>
                <p className="muted">Your next great conversation is waiting.</p>
                <form
                    onSubmit={submit}
                    className="form-stack"
                >
                    <label htmlFor="username">Username</label>
                    <div className="input-wrap">
                        <UserRound size={18} />
                        <input
                            id="username"
                            autoComplete="username"
                            required
                            placeholder="Your username"
                            value={form.username}
                            onChange={(e) => setForm({ ...form, username: e.target.value })}
                        />
                    </div>
                    <div className="label-row">
                        <label htmlFor="password">Password</label>
                        <button
                            className="text-button"
                            type="button"
                            onClick={() => setForgot(true)}
                        >
                            Forgot password?
                        </button>
                    </div>
                    <div className="input-wrap">
                        <LockKeyhole size={18} />
                        <input
                            id="password"
                            autoComplete="current-password"
                            required
                            type={visible ? "text" : "password"}
                            placeholder="Your password"
                            value={form.password}
                            onChange={(e) => setForm({ ...form, password: e.target.value })}
                        />
                        <IconButton
                            label={visible ? "Hide password" : "Show password"}
                            onClick={() => setVisible(!visible)}
                        >
                            {visible ? <EyeOff size={18} /> : <Eye size={18} />}
                        </IconButton>
                    </div>
                    {error && (
                        <p
                            role="alert"
                            className="notice notice-error"
                        >
                            {error}
                        </p>
                    )}
                    <button
                        className="button button-primary full-width"
                        disabled={busy}
                    >
                        {busy ? (
                            <LoaderCircle
                                size={18}
                                className="spin"
                            />
                        ) : (
                            <MessageCircle size={18} />
                        )}
                        {busy ? "Signing you in…" : "Let’s talk"}
                    </button>
                </form>
                <div className="auth-divider">
                    <span /> YOUR CIRCLE STARTS HERE <span />
                </div>
                <p className="auth-switch">
                    Not on Sphere yet? <Link to="/signup">Join the conversation</Link>
                </p>
            </div>
            {forgot && <ForgotPassword onClose={() => setForgot(false)} />}
        </AuthLayout>
    );
}
