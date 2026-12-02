import { KeyRound } from "lucide-react";
import { Modal } from "../components/ui";
export default function ForgotPassword({ onClose }) {
    return (
        <Modal
            title="Account recovery"
            onClose={onClose}
        >
            <div className="modal-body">
                <span className="section-icon">
                    <KeyRound />
                </span>
                <h3>Need a fresh start?</h3>
                <p className="muted">
                    Password recovery isn’t available in Sphere yet. If you remember your password,
                    return to sign in and try again.
                </p>
                <p className="notice">
                    Your password also unlocks your encrypted messages. Keep it somewhere safe.
                </p>
                <button
                    className="button button-primary full-width"
                    onClick={onClose}
                >
                    Back to sign in
                </button>
            </div>
        </Modal>
    );
}
