import { useContext, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Camera, Check, LoaderCircle } from "lucide-react";
import { UserContext } from "../context/userContext";
import { getUserData } from "../modules/userData";
import {
    updateName,
    updateBio,
    updateProfilePicUrl,
    uploadProfilePic,
} from "../modules/userService";
import { AuthLayout, Avatar } from "../components/ui";
export default function OnBoardingPage() {
    const { userData, setUserData } = useContext(UserContext);
    const [form, setForm] = useState({
        firstname: userData?.firstname || "",
        lastname: userData?.lastname || "",
        bio: userData?.bio || "",
    });
    const [photo, setPhoto] = useState(userData?.profilepicUrl);
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState("");
    const file = useRef(null);
    const navigate = useNavigate();
    const change = (e) => setForm({ ...form, [e.target.name]: e.target.value });
    const upload = async (e) => {
        const selected = e.target.files?.[0];
        if (!selected) return;
        setBusy(true);
        setError("");
        try {
            const url = await uploadProfilePic(selected);
            if (!url || (await updateProfilePicUrl(userData.id, url)) !== 200) throw new Error();
            setPhoto(url);
        } catch {
            setError("Couldn’t upload your photo. Try another image.");
        } finally {
            setBusy(false);
        }
    };
    const submit = async (e) => {
        e.preventDefault();
        setBusy(true);
        setError("");
        try {
            const name = await updateName({
                userId: Number(userData.id),
                firstname: form.firstname,
                lastname: form.lastname,
            });
            const bio = await updateBio({ userId: Number(userData.id), bio: form.bio });
            if (!name.success || !bio.success) throw new Error();
            const data = await getUserData(userData.id);
            setUserData((prev) => ({ ...prev, ...data }));
            navigate("/homepage");
        } catch {
            setError("Couldn’t save your profile. Please try again.");
        } finally {
            setBusy(false);
        }
    };
    return (
        <AuthLayout signup>
            <div className="auth-card">
                <span className="eyebrow">ONE LAST LITTLE THING</span>
                <h2>Put a face to the hello.</h2>
                <p className="muted">Help your people recognize you.</p>
                <div className="onboarding-photo">
                    <Avatar
                        user={{ ...userData, ...form, profilepicUrl: photo }}
                        size="avatar-large"
                    />
                    <button
                        className="button button-secondary button-small"
                        disabled={busy}
                        onClick={() => file.current?.click()}
                    >
                        <Camera size={17} />
                        Choose photo
                    </button>
                    <input
                        hidden
                        ref={file}
                        type="file"
                        accept="image/*"
                        onChange={upload}
                    />
                </div>
                <form
                    className="form-stack"
                    onSubmit={submit}
                >
                    <div className="field-grid">
                        <div>
                            <label htmlFor="firstname">First name</label>
                            <input
                                className="field"
                                required
                                id="firstname"
                                name="firstname"
                                autoComplete="given-name"
                                value={form.firstname}
                                onChange={change}
                            />
                        </div>
                        <div>
                            <label htmlFor="lastname">Last name</label>
                            <input
                                className="field"
                                id="lastname"
                                name="lastname"
                                autoComplete="family-name"
                                value={form.lastname}
                                onChange={change}
                            />
                        </div>
                    </div>
                    <label htmlFor="bio">
                        Your bio <span className="muted">(optional)</span>
                    </label>
                    <textarea
                        className="field"
                        id="bio"
                        name="bio"
                        rows={2}
                        placeholder="A little glimpse of your world…"
                        value={form.bio}
                        onChange={change}
                    />
                    {error && (
                        <p
                            role="alert"
                            className="notice notice-error"
                        >
                            {error}
                        </p>
                    )}
                    <button
                        className="button button-primary"
                        disabled={busy}
                    >
                        {busy ? (
                            <LoaderCircle
                                className="spin"
                                size={18}
                            />
                        ) : (
                            <Check size={18} />
                        )}
                        Let’s get you connected
                    </button>
                </form>
            </div>
        </AuthLayout>
    );
}
