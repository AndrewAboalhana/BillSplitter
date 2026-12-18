/**
 * Split Admin entry.
 *
 * Created by Andrew Abo Alhana — AA
 */
import { createRoot } from "react-dom/client";
import { App } from "./App";

const style = document.createElement("style");
style.textContent = `body{margin:0;background:#0B1511;color:#EEF3EE;font-family:'Readex Pro',sans-serif}
a{color:#C6F24E}a:hover{color:#E2FF8A}*:focus-visible{outline:2px solid #C6F24E;outline-offset:2px}
input::placeholder,textarea::placeholder{color:#7F8F86}
@media (max-width:900px){.grid{grid-template-columns:1fr!important}.grid>*{grid-column:auto!important}}`;
document.head.appendChild(style);
createRoot(document.getElementById("root")!).render(<App />);
