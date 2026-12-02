import { useContext, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Camera, Ban, Trash2, Save, LoaderCircle, ChevronDown } from "lucide-react";
import {
    deleteUserAccount,
    unblockUser,
    updateBio,
    updateName,
    getBlockedUsersList,
    uploadProfilePic,
    updateProfilePicUrl,
} from "../modules/userService";
import { UserContext } from "../context/userContext";
import { Avatar } from "./ui";
export default function UserProfile({
    userData,
    onBioUpdated,
    onNameUpdated,
    onProfilePicUpdated,
}) {
    const [form, setForm] = useState({
        firstname: userData.firstname || "",
        lastname: userData.lastname || "",
        bio: userData.bio || "",
    });
    const [busy, setBusy] = useState(false);
    const [message, setMessage] = useState("");
    const [blocked, setBlocked] = useState(null);
    const [confirm, setConfirm] = useState(false);
    const file = useRef(null);
    const navigate = useNavigate();
    const { setUserData } = useContext(UserContext);
    const change = (e) => setForm({ ...form, [e.target.name]: e.target.value });
    const save = async (e) => {
        e.preventDefault();
        setBusy(true);
        setMessage("");
        try {
            const name = await updateName({
                userId: Number(userData.id),
                firstname: form.firstname,
                lastname: form.lastname,
            });
            const bio = await updateBio({ userId: Number(userData.id), bio: form.bio });
            if (name.success) onNameUpdated?.();
            if (bio.success) onBioUpdated?.();
            setMessage(
                name.success && bio.success
                    ? "Looking good. Your profile is updated."
                    : "Some changes couldn’t be saved. Please try again."
            );
        } finally {
            setBusy(false);
        }
    };
    const photo = async (e) => {
        const selected = e.target.files?.[0];
        if (!selected) return;
        setBusy(true);
        setMessage("");
        try {
            const url = await uploadProfilePic(selected);
            if (!url || (await updateProfilePicUrl(userData.id, url)) !== 200) throw new Error();
            onProfilePicUpdated?.();
            setMessage("Profile photo updated.");
        } catch {
            setMessage("Couldn’t upload your photo. Please try again.");
        } finally {
            setBusy(false);
            e.target.value = "";
        }
    };
    const loadBlocked = async () => {
        if (blocked !== null) {
            setBlocked(null);
            return;
        }
        setBusy(true);
        try {
            const result = await getBlockedUsersList(userData.id);
            if (result.success) setBlocked(result.data || []);
            else setMessage("Couldn’t load blocked people.");
        } finally {
            setBusy(false);
        }
    };
    const unblock = async (id) => {
        setBusy(true);
        try {
            const result = await unblockUser({ userId: Number(userData.id), blockedUser: id });
            if (result.success) {
                setBlocked((prev) => prev.filter((u) => u.id !== id));
                setMessage("Unblocked. Add them as a friend to chat again.");
            } else setMessage("Couldn’t unblock this person.");
        } finally {
            setBusy(false);
        }
    };
    const remove = async () => {
        setBusy(true);
        try {
            const result = await deleteUserAccount(userData.id);
            if (result.success) {
                localStorage.removeItem("token");
                sessionStorage.removeItem("sess_pass");
                setUserData(null);
                navigate("/");
            } else setMessage("Couldn’t delete your account. Please try again.");
        } finally {
            setBusy(false);
        }
    };
    return (
        <div className="modal-body profile-body">
            <div className="profile-hero">
                <div className="profile-avatar">
                    <Avatar
                        user={userData}
                        size="avatar-large"
                    />
                    <button
                        aria-label="Change profile photo"
                        disabled={busy}
                        onClick={() => file.current?.click()}
                    >
                        <Camera size={17} />
                    </button>
                    <input
                        type="file"
                        ref={file}
                        hidden
                        accept="image/*"
                        onChange={photo}
                    />
                </div>
                <h3>{userData.firstname || userData.username}</h3>
                <p className="muted">
                    @{userData.username} · {userData.email}
                </p>
            </div>
            <form
                className="form-stack"
                onSubmit={save}
            >
                <div className="field-grid">
                    <div>
                        <label htmlFor="firstname">First name</label>
                        <input
                            className="field"
                            id="firstname"
                            name="firstname"
                            required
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
                            value={form.lastname}
                            onChange={change}
                        />
                    </div>
                </div>
                <label htmlFor="bio">A little about you</label>
                <textarea
                    className="field"
                    id="bio"
                    name="bio"
                    rows={3}
                    placeholder="Your world, in a few words."
                    value={form.bio}
                    onChange={change}
                />
                <button
                    className="button button-primary"
                    disabled={busy}
                >
                    {busy ? (
                        <LoaderCircle
                            size={17}
                            className="spin"
                        />
                    ) : (
                        <Save size={17} />
                    )}
                    Save changes
                </button>
            </form>
            {message && (
                <p
                    className="notice"
                    role="status"
                >
                    {message}
                </p>
            )}
            <div className="profile-settings">
                <button
                    disabled={busy}
                    onClick={loadBlocked}
                >
                    <Ban size={18} />
                    <span>Blocked people</span>
                    <ChevronDown size={17} />
                </button>
                {blocked && (
                    <div className="blocked-list">
                        {blocked.length ? (
                            blocked.map((u) => (
                                <div key={u.id}>
                                    <span>{u.email}</span>
                                    <button
                                        className="text-button"
                                        disabled={busy}
                                        onClick={() => unblock(u.id)}
                                    >
                                        Unblock
                                    </button>
                                </div>
                            ))
                        ) : (
                            <p className="muted">No blocked people. Keep your circle kind.</p>
                        )}
                    </div>
                )}
                <button
                    className="danger-text"
                    onClick={() => setConfirm(!confirm)}
                >
                    <Trash2 size={18} />
                    <span>Delete account</span>
                    <ChevronDown size={17} />
                </button>
                {confirm && (
                    <div className="notice notice-error">
                        <p>Delete your account and its data? This action cannot be undone.</p>
                        <div className="button-row">
                            <button
                                className="button button-secondary"
                                onClick={() => setConfirm(false)}
                            >
                                Cancel
                            </button>
                            <button
                                className="button button-danger"
                                disabled={busy}
                                onClick={remove}
                            >
                                Delete my account
                            </button>
                        </div>
                    </div>
                )}
            </div>
        </div>
    );
}
