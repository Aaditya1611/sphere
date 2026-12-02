import { BrowserRouter as Router, Route, Routes } from "react-router-dom";
import { lazy, Suspense } from "react";
import Login from "./login/loginpage";
const Signup = lazy(() => import("./signup/signupPage"));
const HomePage = lazy(() => import("./home/homepage"));
const HelpMe = lazy(() => import("./help/helpme"));
const OnBoadringPage = lazy(() => import("./signup/onboardingPage"));
import { UserProvider } from "./context/userContext";
import ProtectedRoute from "./components/protectedroutes";

const App = () => {
    return (
        <Router>
            <div>
                <UserProvider>
                    <Suspense
                        fallback={
                            <div
                                className="app-loading"
                                role="status"
                            >
                                Getting your space ready…
                            </div>
                        }
                    >
                        <Routes>
                            <Route
                                path="/"
                                element={<Login />}
                            />
                            <Route
                                path="/signup"
                                element={<Signup />}
                            />
                            <Route
                                path="/helpme"
                                element={<HelpMe />}
                            />
                            <Route element={<ProtectedRoute />}>
                                <Route
                                    path="/homepage"
                                    element={<HomePage />}
                                />
                                <Route
                                    path="/onboarding"
                                    element={<OnBoadringPage />}
                                />
                            </Route>
                        </Routes>
                    </Suspense>
                </UserProvider>
            </div>
        </Router>
    );
};

export default App;
