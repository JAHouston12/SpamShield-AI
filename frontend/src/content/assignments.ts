/**
 * Course assignments. To add one: drop the PDF in `frontend/public/assignments/` and append an entry
 * below. The index page, detail page, and static routes are generated from this list.
 */
export interface Assignment {
  slug: string;
  number: number;
  title: string;
  subtitle: string;
  /** ISO date (YYYY-MM-DD); optional because older work may not have a recorded date. */
  submitted?: string;
  status: "submitted" | "in-progress" | "planned";
  summary: string;
  /** Path under `public/`, served as a static file. */
  pdf?: string;
  pages?: number;
  topics: string[];
  highlights: { label: string; value: string }[];
  /** Related pages in this site that implement or extend the assignment. */
  related: { href: string; label: string }[];
  /** Renders a rich in-page write-up instead of a PDF. Keys map to components in the detail page. */
  body?: "ddos" | "assistant";
  /** Embedded movie: a file under `public/` (`src`) or an unlisted YouTube video (`youtubeId`). */
  video?: { title: string; heading?: string; src?: string; poster?: string; youtubeId?: string; caption?: string };
}

export const ASSIGNMENTS: Assignment[] = [
  {
    slug: "assignment-9",
    number: 9,
    title: "Assignment 9",
    subtitle: "Roblox Multiplayer: Client–Server Design for a Shared Catwalk Bridge",
    status: "submitted",
    summary:
      "Client–server write-up for a Roblox factory level: a player touches a neon ConsoleLight, the server validates the player and an isActive debounce, then extends a shared CatwalkBridge for six seconds so every client sees the same result. Includes the client/server diagram, explanation, a two-player test log, and AI verification notes.",
    pdf: "/assignments/assignment-9.pdf",
    pages: 2,
    topics: ["Roblox Studio", "Client–server model", "Server authority", "Debounce", "Multiplayer testing", "AI-assisted scripting"],
    highlights: [
      { label: "Interaction", value: "Touched event on ConsoleLight (red → green) extends CatwalkBridge" },
      { label: "Server duties", value: "Validate Player, check isActive guard, set Transparency/CanCollide, reset after 6 s" },
      { label: "Test", value: "Roblox Studio Test → 2 Players: both clients saw the same bridge and retract" },
      { label: "AI used", value: "Gemini (server-controlled bridge with isActive guard in ServerScriptService)" },
    ],
    related: [
      { href: "/assignments/assignment-8", label: "Assignment 8 (assistant + monitor)" },
      { href: "/security", label: "Threat model and attacks" },
    ],
  },
  {
    slug: "assignment-10",
    number: 10,
    title: "Assignment 10",
    subtitle: "Visualization-Based Model Evaluation: Charts, Generalization, and Dashboard Evidence",
    status: "submitted",
    submitted: "2026-11-22",
    summary:
      "Evaluation report for ten SMS spam classifiers with Accuracy/Precision/Recall/F1 comparisons, ROC and Precision–Recall curves, the best-model confusion matrix, train-versus-test and learning-curve analysis, and the interactive /evaluation dashboard on this site.",
    pdf: "/assignments/assignment-10.pdf",
    pages: 7,
    topics: ["Model evaluation", "ROC / PR curves", "Overfitting analysis", "Learning curves", "Visualization dashboard"],
    highlights: [
      { label: "Models compared", value: "10 traditional classifiers (same split and features)" },
      { label: "Best overall", value: "XGBoost · Acc 0.9894 · F1 0.9562 · FP 1" },
      { label: "Proposed vs baseline", value: "Random Forest precision 0.9535; FP 9→6 vs Logistic Regression" },
      { label: "Dashboard", value: "/evaluation (ROC, PR, train/test gaps, confusion matrices)" },
    ],
    related: [
      { href: "/evaluation", label: "Interactive evaluation dashboard" },
      { href: "/models", label: "Model catalog" },
      { href: "/assignments/assignment-8", label: "Assignment 8 (assistant + monitor)" },
    ],
  },
  {
    slug: "assignment-8",
    number: 8,
    title: "Assignment 8",
    subtitle: "Intrusion Detection and an AI Assistant for Interactive Website Control",
    status: "submitted",
    submitted: "2026-11-07",
    summary:
      "A security monitoring dashboard that detects brute force, credential stuffing, SQL injection, XSS, an HTTP flood, and impossible travel in a week of logs, plus Shield: a talking assistant that controls this website by text or voice and answers computer-security questions.",
    topics: ["Intrusion detection", "Security monitoring", "AI chatbot", "Voice commands", "Digital human", "Security education"],
    highlights: [
      { label: "Assistant", value: "Shield: chat + voice + animated avatar, on every page" },
      { label: "Website control", value: "Background color/image, dark/light mode, text size, music, training video, navigation, reset" },
      { label: "Security Q&A", value: "TF-IDF retrieval over a curated knowledge base; optional Gemini grounding" },
      { label: "Monitoring", value: "6 detection rules, threat level, normal vs suspicious analysis" },
    ],
    related: [
      { href: "/monitor", label: "Security Monitor dashboard" },
      { href: "/assignments/assignment-7", label: "Assignment 7 (training video)" },
      { href: "/security", label: "Security analysis" },
    ],
    body: "assistant",
    video: {
      title: "Demo: controlling the website with Shield and asking security questions",
      heading: "Demonstration video",
      src: "",
    },
  },
  {
    slug: "assignment-7",
    number: 7,
    title: "Assignment 7",
    subtitle: "DoS/DDoS Attacks, Website Availability, and AI Movie Creation",
    status: "submitted",
    submitted: "2026-10-25",
    summary:
      "Data-driven DDoS detection on the public CIC-IDS2017 Friday DDoS capture: normal vs attack traffic analysis, a volume threshold, a single-feature rule, Isolation Forest anomaly detection, and Logistic Regression vs Random Forest, plus an AI-generated movie about restoring website availability.",
    topics: ["DoS vs DDoS", "Website availability", "CIC-IDS2017", "Anomaly detection", "Random Forest", "Google Flow"],
    highlights: [
      { label: "Research question", value: "Can data-driven methods detect the abnormal network traffic of a DDoS attack?" },
      { label: "Dataset", value: "CIC-IDS2017, Friday DDoS (225,745 flows, Hugging Face / Kaggle)" },
      { label: "Methods", value: "Volume threshold, single-feature rule, Isolation Forest, Logistic Regression, Random Forest" },
      { label: "Metrics", value: "Precision, Recall, F1-Score, Confusion matrix, ROC-AUC" },
    ],
    related: [
      { href: "/security", label: "Threat model and attacks" },
      { href: "/evaluation", label: "Same metrics on the spam models" },
    ],
    body: "ddos",
    video: {
      title: "Restoring availability: an AI movie about DDoS detection",
      src: "/videos/assignment-7.mp4",
      poster: "/videos/assignment-7-poster.jpg",
      caption: "Generated with Google Flow: four 8-second scenes edited into one 30-second movie",
    },
  },
  {
    slug: "assignment-6",
    number: 6,
    title: "Assignment 6",
    subtitle: "XSS Security and AI Research Method",
    status: "submitted",
    summary:
      "Research method for spam detection using machine learning: problem statement, method selection, a Logistic Regression baseline, a Random Forest improvement with TF-IDF features, experimental design, expected results, limitations, and the plan for a web-based detector.",
    pdf: "/assignments/assignment-6.pdf",
    pages: 7,
    topics: ["Spam detection", "Research method", "Random Forest", "Logistic Regression", "TF-IDF"],
    highlights: [
      { label: "Research question", value: "Can machine learning improve spam detection accuracy compared to a basic baseline model?" },
      { label: "Dataset", value: "SMS Spam Collection (5,574 messages, Kaggle)" },
      { label: "Baseline", value: "Logistic Regression" },
      { label: "Proposed model", value: "Random Forest with TF-IDF" },
      { label: "Metrics", value: "Accuracy, Precision, Recall, F1-Score" },
      { label: "Planned split", value: "70% train · 15% validation · 15% test" },
    ],
    related: [
      { href: "/evaluation", label: "Measured results" },
      { href: "/models", label: "All ten models" },
      { href: "/detector", label: "Live detector (website implementation)" },
      { href: "/report?tab=report", label: "Final report" },
    ],
  },
  {
    slug: "lab-6",
    number: 6,
    title: "Lab 6",
    subtitle: "Vulnerability Scanners and Port Scanners: Online and Local Reconnaissance",
    status: "submitted",
    summary:
      "Written answers for Projects 6-1 to 6-3: ease of use of an online vulnerability assessment program, open versus closed versus blocked ports from an online port scan, and how local port-scan and network-control information is valuable to an attacker during reconnaissance.",
    pdf: "/assignments/lab-6.pdf",
    pages: 2,
    topics: ["Vulnerability assessment", "Port scanning", "Open / closed / filtered", "Reconnaissance", "Attack surface"],
    highlights: [
      { label: "Project 6-1", value: "Online vulnerability scanner: easy to use; flags missing updates; recommended" },
      { label: "Project 6-2", value: "Online port scan: 80/443 open on web servers; closed = no listener; blocked = firewall-filtered" },
      { label: "Project 6-3", value: "Local scan: open ports and discovered hosts/services map the attack surface" },
    ],
    related: [
      { href: "/assignments/lab-4", label: "Lab 4 (port scanning and CVSS)" },
      { href: "/security", label: "Threat model and attacks" },
    ],
  },
  {
    slug: "lab-5",
    number: 5,
    title: "Lab 5",
    subtitle: "Password Cracking: Hashes, Dictionary, Hybrid, and Brute-Force Attacks",
    status: "submitted",
    summary:
      "Lab worksheet for password cracking with John the Ripper: how stored password hashes are obtained and compared against generated candidates, the dictionary, hybrid, and brute-force attack methods, and the procedure and note fields for the passwd.des and passwd.md5 runs and the PC password-cracking step.",
    pdf: "/assignments/lab-5.pdf",
    pages: 1,
    topics: ["Authentication", "Password hashes", "John the Ripper", "Dictionary attack", "Brute force", "Hybrid attack"],
    highlights: [
      { label: "Concept", value: "Cracking tools hash candidate passwords and compare them to the captured hash" },
      { label: "Attack types", value: "Dictionary, hybrid, and brute-force (days to months)" },
      { label: "Runs", value: "john passwd.des, john passwd.md5, and the --wordlist --rules run (steps 6-12)" },
      { label: "Note", value: "The submitted PDF lists the procedure fields; the result values are not filled in" },
    ],
    related: [
      { href: "/assignments/lab-6", label: "Lab 6 (scanners)" },
      { href: "/security", label: "Threat model and attacks" },
    ],
  },
  {
    slug: "lab-4",
    number: 4,
    title: "Lab 4",
    subtitle: "Port Scanning and System Vulnerability: Host Discovery, TCP Ports, and CVSS",
    status: "submitted",
    summary:
      "Summary and troubleshooting report: ICMP ping sweep and ARP behavior for host discovery, TCP port enumeration with Test-NetConnection and a .NET TcpClient sweep in place of Nmap, a comparison of connect and SYN scans, and research on CVE-2022-30216 with its CVSS v3.1 score of 8.8.",
    pdf: "/assignments/lab-4.pdf",
    pages: 2,
    topics: ["Host discovery", "TCP port scan", "Connect vs SYN scan", "CVE / NVD", "CVSS", "Nessus"],
    highlights: [
      { label: "Lab 4.1", value: "Ping sweep returned zero replies; port 135 (RPC) open via Test-NetConnection" },
      { label: "Scan mechanics", value: "User-mode sockets do a full handshake (Nmap -sT), not a half-open -sS scan" },
      { label: "Lab 4.2", value: "CVE-2022-30216 (Windows Server Service tampering): CVSS 8.8 High, AV:N/AC:L/PR:L" },
      { label: "Troubleshooting", value: "A .NET TcpClient sweep stalled 634 s; fixed with try/catch and a 500 ms timeout" },
    ],
    related: [
      { href: "/assignments/lab-3", label: "Lab 3 (ARP, ICMP, TCP vs UDP)" },
      { href: "/assignments/lab-6", label: "Lab 6 (scanners)" },
      { href: "/security", label: "Threat model and attacks" },
    ],
  },
  {
    slug: "lab-3",
    number: 3,
    title: "Lab 3",
    subtitle: "Packet Analysis and Email Spoofing: ARP, ICMP, TCP vs UDP, and /etc/passwd",
    status: "submitted",
    summary:
      "Question-and-answer report on ARP fields and request versus reply packets, the ICMP protocol that ping uses, TCP versus UDP headers, the contents of /etc/passwd, and how email spoofing works and how SPF, DKIM, DMARC, and message headers help identify a true sender. The answers are research-based because the lab computer was unavailable.",
    pdf: "/assignments/lab-3.pdf",
    pages: 2,
    topics: ["ARP", "ICMP / ping", "TCP vs UDP", "/etc/passwd", "Email spoofing", "SPF / DKIM / DMARC"],
    highlights: [
      { label: "ARP", value: "Request is broadcast; reply is unicast with the requested MAC address" },
      { label: "Ping", value: "Uses ICMP Echo Request and Echo Reply" },
      { label: "TCP vs UDP", value: "TCP adds sequence numbers, acknowledgments, and flags; UDP is smaller and faster" },
      { label: "Spoofing", value: "Check full email headers and SPF/DKIM/DMARC to find the true sender" },
    ],
    related: [
      { href: "/assignments/lab-1", label: "Lab 1 (IP config, ping, tracert, ARP)" },
      { href: "/assignments/lab-4", label: "Lab 4 (port scanning and CVSS)" },
      { href: "/security", label: "Threat model and attacks" },
    ],
  },
  {
    slug: "lab-2",
    number: 2,
    title: "Lab 2",
    subtitle: "Network Configuration and Connectivity: Name Resolution, DNS, and IPv6",
    status: "submitted",
    submitted: "2026-11-12",
    summary:
      "Laboratory report for CPS 3498 exploring basic network configuration and connectivity on Windows 11: ipconfig and loopback tests for IPv4/IPv6, localhost and hosts-file name resolution, nslookup and netstat, and IPv6 addressing with netsh.",
    pdf: "/assignments/lab-2.pdf",
    pages: 12,
    topics: ["ipconfig", "hosts file", "DNS / nslookup", "netstat", "IPv6", "netsh"],
    highlights: [
      { label: "Course", value: "CPS 3498 · Dr. Bin Hu" },
      { label: "Lab 2.1 A", value: "Localhost system info, IPv4/IPv6 loopback, hosts file (me / winserv)" },
      { label: "Lab 2.1 B", value: "nslookup and netstat (DNS server openrg.home; PID/exe options)" },
      { label: "Lab 2.2", value: "IPv6 addresses via netsh (temporary, public, and link-local)" },
    ],
    related: [
      { href: "/assignments/lab-1", label: "Lab 1 (IP config, ping, tracert, ARP)" },
      { href: "/security", label: "Threat model and attacks" },
    ],
  },
  {
    slug: "lab-1",
    number: 1,
    title: "Lab 1",
    subtitle: "Identity and Security: Windows IP Configuration, ping, tracert, and ARP",
    status: "submitted",
    submitted: "2026-10-29",
    summary:
      "Laboratory report for CPS 3498 exploring a Windows client's network identity: reading the IP configuration with ipconfig, testing reachability and latency with ping, mapping routes to kean.edu and google.com with tracert, and inspecting IP-to-MAC mappings in the ARP cache.",
    pdf: "/assignments/lab-1.pdf",
    pages: 12,
    topics: ["ipconfig", "DHCP", "Subnet masks", "ping / TTL", "tracert", "ARP"],
    highlights: [
      { label: "Course", value: "CPS 3498 · Dr. Bin Hu" },
      { label: "Lab 1.1", value: "Windows client IP configuration (ipconfig /all, /renew, /release)" },
      { label: "Lab 1.2 A", value: "ping the gateway (avg 2 ms, TTL 64) and tracert to kean.edu and google.com (8 hops)" },
      { label: "Lab 1.2 B", value: "ARP cache inspection with arp -a" },
    ],
    related: [{ href: "/security", label: "Threat model and attacks" }],
  },
];

export const getAssignment = (slug: string) => ASSIGNMENTS.find((a) => a.slug === slug);

export const sortedAssignments = () => [...ASSIGNMENTS].sort((a, b) => b.number - a.number);
