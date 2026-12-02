import { useState, useContext } from "react";
import { Link } from "react-router-dom";
import { Mail, Check, LoaderCircle, Sparkles } from "lucide-react";
import { sendOtp, signup, verifyOtp } from "../modules/authService";
import { UserContext } from "../context/userContext";
import { generateKeyPair, encryptPrivateKey } from "../modules/cryptoUtils";
import { AuthLayout } from "../components/ui";

export default function Signup() {
    const [form, setForm] = useState({ email: "", username: "", password: "", otp: "" });
    const [step, setStep] = useState(0);
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState("");
    const { setUserData } = useContext(UserContext);
    const change = (e) => setForm({ ...form, [e.target.name]: e.target.value });
    const submit = async (e) => {
        e.preventDefault();
        setBusy(true);
        setError("");
        try {
            if (step === 0) {
                if (await sendOtp(form.email)) setStep(1);
                else setError("Could not send a code. Please try again.");
            } else if (step === 1) {
                if (await verifyOtp(form.email, form.otp)) setStep(2);
                else setError("That code didn’t work. Please check it and try again.");
            } else {
                const { publicKey, privateKey } = await generateKeyPair();
                const response = await signup({
                    email: form.email,
                    username: form.username,
                    password: form.password,
                    publicKey,
                    privateKey: encryptPrivateKey(privateKey, form.password),
                });
                if (response.success) {
                    sessionStorage.setItem("sess_pass", form.password);
                    if (response.data.token) localStorage.setItem("token", response.data.token);
                    setUserData(response.data);
                    setStep(3);
                } else
                    setError(
                        "Could not create your account. The username or email may already be registered."
                    );
            }
        } catch {
            setError("Something went wrong. Please try again.");
        } finally {
            setBusy(false);
        }
    };
    return (
        <AuthLayout signup>
            <div className="auth-card">
                <span className="section-icon">{step === 3 ? <Check /> : <Sparkles />}</span>
                <span className="eyebrow">FIND YOUR CIRCLE</span>
                <h2>
                    {step === 3
                        ? "You’re in."
                        : step === 1
                          ? "Check your inbox."
                          : step === 2
                            ? "Make it yours."
                            : "Good things start here."}
                </h2>
                <p className="muted">
                    {step === 1
                        ? `We sent a 6-digit code to ${form.email}.`
                        : step === 2
                          ? "Choose the details for your new Sphere account."
                          : step === 3
                            ? "A few finishing touches, then you’re ready to connect."
                            : "A space for you and the people who matter."}
                </p>
                <div className="step-track">
                    {[0, 1, 2].map((i) => (
                        <span
                            key={i}
                            className={step >= i ? "complete" : ""}
                        />
                    ))}
                </div>
                {step < 3 ? (
                    <form
                        className="form-stack"
                        onSubmit={submit}
                    >
                        {step === 0 && (
                            <>
                                <label htmlFor="email">Email address</label>
                                <div className="input-wrap">
                                    <Mail size={18} />
                                    <input
                                        id="email"
                                        name="email"
                                        type="email"
                                        autoComplete="email"
                                        required
                                        placeholder="you@example.com"
                                        value={form.email}
                                        onChange={change}
                                    />
                                </div>
                            </>
                        )}
                        {step === 1 && (
                            <>
                                <label htmlFor="otp">Verification code</label>
                                <input
                                    className="field otp-field"
                                    id="otp"
                                    name="otp"
                                    autoComplete="one-time-code"
                                    inputMode="numeric"
                                    pattern="[0-9]{6}"
                                    maxLength={6}
                                    required
                                    placeholder="000000"
                                    value={form.otp}
                                    onChange={change}
                                />
                                <button
                                    type="button"
                                    className="text-button"
                                    onClick={() => {
                                        setStep(0);
                                        setError("");
                                    }}
                                >
                                    Change email or resend code
                                </button>
                            </>
                        )}
                        {step === 2 && (
                            <>
                                <label htmlFor="username">Username</label>
                                <input
                                    className="field"
                                    id="username"
                                    name="username"
                                    autoComplete="username"
                                    required
                                    value={form.username}
                                    onChange={change}
                                    placeholder="Choose your username"
                                />
                                <label htmlFor="password">Password</label>
                                <input
                                    className="field"
                                    id="password"
                                    name="password"
                                    autoComplete="new-password"
                                    type="password"
                                    required
                                    value={form.password}
                                    onChange={change}
                                    placeholder="Create a password"
                                />
                            </>
                        )}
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
                            {busy && (
                                <LoaderCircle
                                    size={18}
                                    className="spin"
                                />
                            )}
                            {busy
                                ? "Just a moment…"
                                : ["Send verification code", "Verify email", "Create account"][
                                      step
                                  ]}
                        </button>
                    </form>
                ) : (
                    <Link
                        className="button button-primary full-width"
                        to="/onboarding"
                    >
                        Set up your profile
                    </Link>
                )}
                <p className="auth-switch">
                    Already have an account? <Link to="/">Sign in</Link>
                </p>
            </div>
        </AuthLayout>
    );
}
