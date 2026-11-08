import { useState } from "react";
import "./App.css";
import Products from "./Products";
import Register from "./Register";
import Login from "./Login";
import Profile from "./Profile";

export default function App() {
  const [view, setView] = useState("products"); // Tab views: 'products' | 'login' | 'register' | 'profile'
  const [currentUser, setCurrentUser] = useState(null);

  return (
      <main>
        <nav style={{ marginBottom: "20px" }}>
          <button onClick={() => setView("products")}>Products</button>
          {!currentUser ? (
              <>
                <button onClick={() => setView("login")}>Login</button>
                <button onClick={() => setView("register")}>Register</button>
              </>
          ) : (
              <>
                <button onClick={() => setView("profile")}>Account ({currentUser.username})</button>
                <button onClick={() => { setCurrentUser(null); setView("products"); }}>Logout</button>
              </>
          )}
        </nav>

        <hr />

        {view === "products" && <Products />}

        {view === "register" && (
            <Register onRegisterSuccess={() => setView("login")} />
        )}

        {view === "login" && (
            <Login
                onLoginSuccess={user => {
                  setCurrentUser(user);
                  setView("profile");
                }}
            />
        )}

        {view === "profile" && currentUser && (
            <Profile
                user={currentUser}
                onUpdateUser={updatedUser => setCurrentUser(updatedUser)}
            />
        )}
      </main>
  );
}