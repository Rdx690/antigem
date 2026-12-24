package ai.antigem.data.vfx

data class VfxCodeFile(val name: String, val content: String)

data class VfxCodeProject(
    val title: String,
    val languageId: String,
    val languageLabel: String,
    val files: List<VfxCodeFile>,
    val features: List<String>,
    val runHint: String
) {
    /** How the whole project looks as one text (preview, copy and the saved bundle file). */
    fun bundleText(): String = buildString {
        appendLine("# " + title + " — " + languageLabel)
        appendLine()
        appendLine("Run: " + runHint)
        appendLine()
        for (f in files) {
            appendLine("===== " + f.name + " =====")
            appendLine(f.content.trimEnd())
            appendLine()
        }
    }
}

/**
 * The code generator: one prompt becomes complete, runnable code files (Python, Node.js, HTML,
 * Bash, Java) saved as a small project you can open in the IDE and run in the app's own terminal.
 * Works fully offline with no key and no usage limit — the templates cover the everyday apps
 * (calculator, todo, games, trackers, servers, web pages...). For anything bigger, turn on
 * "Use online AI brain" (custom code from the chosen model) or Send to AI chat and let a coding
 * agent build the full project.
 */
object VfxCodeEngine {

    val languages = listOf(
        "AUTO" to "Auto",
        "python" to "Python",
        "node" to "Node.js",
        "html" to "HTML",
        "bash" to "Bash",
        "java" to "Java",
        "kotlin" to "Kotlin / Android"
    )

    fun languageLabel(id: String): String = when (id) {
        "python" -> "Python"; "node" -> "Node.js"; "html" -> "HTML"; "bash" -> "Bash"
        "java" -> "Java"; "kotlin" -> "Kotlin / Android"; else -> "Auto"
    }

    fun detectLanguage(prompt: String, override: String = "AUTO"): String {
        if (override != "AUTO") return override
        val p = prompt.lowercase()
        fun has(vararg w: String) = w.any { it in p }
        return when {
            has("python", "py file", ".py", "pandas", "django", "flask") -> "python"
            has("node", "nodejs", "node.js", "npm", "express", "javascript server") -> "node"
            has("html", "website", "web page", "webpage", "landing page", "webpage") -> "html"
            has("bash", "shell script", "terminal script", ".sh") -> "bash"
            has("kotlin", "android app", "android studio", "jetpack") -> "kotlin"
            has("java") -> "java"
            has("javascript", "js page", "web app") -> "html"
            else -> "python"
        }
    }

    private fun safeTitle(prompt: String): String =
        VfxPrompt.title(prompt).replace("\"", "").replace("'", "").replace("\n", " ").take(50)

    fun generate(prompt: String, override: String = "AUTO"): VfxCodeProject {
        val title = safeTitle(prompt)
        val lang = detectLanguage(prompt, override)
        val project = when (lang) {
            "node" -> nodeProject(prompt, title)
            "html" -> htmlProject(prompt, title)
            "bash" -> bashProject(prompt, title)
            "java" -> javaProject(prompt, title)
            "kotlin" -> kotlinProject(prompt, title)
            else -> pythonProject(prompt, title)
        }
        val readme = buildString {
            appendLine("# " + project.title)
            appendLine()
            appendLine("Language: " + project.languageLabel)
            appendLine()
            appendLine("## Features")
            for (f in project.features) appendLine("- " + f)
            appendLine()
            appendLine("## How to run")
            appendLine(project.runHint)
            appendLine()
            appendLine("Made with VFX AI Studio (Code mode).")
        }
        return project.copy(files = project.files + VfxCodeFile("README.md", readme))
    }

    private fun fill(template: String, title: String): String =
        template.replace("%%TITLE%%", title).replace("%%D%%", "$")

    // ------------------------------------------------------------------ Python

    private fun pythonProject(prompt: String, title: String): VfxCodeProject {
        val p = prompt.lowercase()
        fun has(vararg w: String) = w.any { it in p }
        val (file, body, features) = when {
            has("password", "paasword", "strong pass") -> Triple("password_gen.py", PY_PASSWORD, listOf("Strong random password generator", "Password strength checker (weak to very strong)", "Asks length, copies nothing, saves nothing"))
            has("marks", "student", "result", "grade", "percentage", "report card", "pariksha") -> Triple("marks_calculator.py", PY_MARKS, listOf("Add subjects till you are done", "Total, average and percentage automatic", "Grade A+ to Fail with top subject"))
            has("quiz", "mcq", "question game", "sawal") -> Triple("quiz_game.py", PY_QUIZ, listOf("6 questions, shuffled every round", "Instant right/wrong feedback", "Final score and rating"))
            has("expense", "kharcha", "money tracker", "hisab kitab", "budget") -> Triple("expense_tracker.py", PY_EXPENSE, listOf("Add expenses with category", "Category-wise totals and grand total", "Saved in expenses.json — data safe re-open pe bhi"))
            has("todo", "task list", "to-do", "kaam list") -> Triple("todo.py", PY_TODO, listOf("Add, view, tick done, delete tasks", "Saved in tasks.json automatically", "Done tasks sorted neeche"))
            has("calculator", "calc", "hisab karo", "add karo") -> Triple("calculator.py", PY_CALC, listOf("+ − × ÷ ekdum easy menu", "Divide-by-zero se crash nahi hoga", "Har calculation ki history dikhta hai"))
            has("guess", "andaza", "number game", "guess game") -> Triple("guess_game.py", PY_GUESS, listOf("Easy/Medium/Hard difficulty", "Too high / too low hints", "Attempts count + best score yaad rehta hai"))
            has("chatbot", "jarvis", "assistant", "baat karo") -> Triple("chatbot.py", PY_CHATBOT, listOf("Time, date, naam jaise sawalon ke jawab", "Simple rule-based dimaag — code samajhna easy", "Apne hisab se naye jawab jod sakte ho"))
            else -> Triple("toolkit.py", PY_TOOLKIT, listOf("Ek app me 4 tools: calculator, guess game, password maker, marks", "Menu se choose karo, baar baar file nahi kholni", "Har tool ka code alag function me — seekhne ke liye best"))
        }
        return VfxCodeProject(title, "python", "Python", listOf(VfxCodeFile(file, fill(body, title))), features,
            "App ke terminal me chalao:  python3 " + file + "  (ya file ko IDE me kholo aur ▶ Run dabao)")
    }

    // ------------------------------------------------------------------ Node.js

    private fun nodeProject(prompt: String, title: String): VfxCodeProject {
        val p = prompt.lowercase()
        fun has(vararg w: String) = w.any { it in p }
        val (file, body, features) = when {
            has("server", "http", "express", "api", "website chalao", "backend") -> Triple("server.js", NODE_SERVER, listOf("Bina kisi library ke HTTP server (sirf Node.js)", "4 routes: /, /api/time, /api/echo, /api/info", "Browser me http://localhost:3000 kholo"))
            has("todo", "task") -> Triple("todo.js", NODE_TODO, listOf("add / list / done / delete commands", "Data todos.json me save hota hai", "Command line se chalao"))
            has("calc", "calculator", "hisab") -> Triple("calculator.js", NODE_CALC, listOf("node calculator.js 12 + 30 jaisa chalao", "add/sub/mul/div words bhi chalte hain", "Galat input pe samjhaega, crash nahi"))
            else -> Triple("toolkit.js", NODE_TOOLKIT, listOf("Ek file, 4 commands: calc, guess, time, password", "Help dekhne ke liye bina argument chalao", "Naya command jodna 2 minute ka kaam"))
        }
        return VfxCodeProject(title, "node", "Node.js", listOf(VfxCodeFile(file, fill(body, title))), features,
            "App ke terminal me chalao:  node " + file + "  |  server.js hai to result pe 'Termux Live' dabao — background me chalega, auto link milega")
    }

    // ------------------------------------------------------------------ HTML

    private fun htmlProject(prompt: String, title: String): VfxCodeProject {
        val p = prompt.lowercase()
        fun has(vararg w: String) = w.any { it in p }
        val (file, body, features) = when {
            has("portfolio", "intro page", "profile", "resume", "apne baare me") -> Triple("portfolio.html", HTML_PORTFOLIO, listOf("Hero section naam aur tagline ke saath", "Skills aur projects cards", "Mobile-friendly, ek file me sab"))
            has("calculator", "calc") -> Triple("calculator.html", HTML_CALC, listOf("Full working calculator browser me", "Keyboard se bhi type kar sakte ho", "Clear, backspace, percentage buttons"))
            has("todo", "task list", "to-do") -> Triple("todo.html", HTML_TODO, listOf("Add / tick / delete tasks browser me", "localStorage me save — band karke kholo toh bhi yaad rehta hai", "Phone pe touch friendly"))
            has("clock", "ghadi", "stopwatch", "timer") -> Triple("clock.html", HTML_CLOCK, listOf("Live badi ghadi (hours:minutes:seconds)", "Stopwatch: start, pause, reset, laps", "Tareekh bhi dikhta hai"))
            has("landing", "product", "shop", "business", "startup", "dost") -> Triple("landing.html", HTML_LANDING, listOf("Hero + features + CTA wala landing page", "Colors aur text badalna easy hai", "Ek file, turant share karne layak"))
            else -> Triple("index.html", HTML_APP, listOf("Naam likho toh greeting, counter, theme toggle", "Ek chhota interactive app page", "Apne idea se sections badhao"))
        }
        return VfxCodeProject(title, "html", "HTML", listOf(VfxCodeFile(file, fill(body, title))), features,
            "File ko studio ke preview me kholo, ya browser me open karo — file ek hi hai, kuch install nahi hota. Termux Live: result pe 'Termux Live' button dabao — server background me chalega aur auto link milega (mobile data OFF pe bhi hotspot/WiFi se khulega)")
    }

    // ------------------------------------------------------------------ Bash / Java / Kotlin

    private fun bashProject(prompt: String, title: String): VfxCodeProject {
        val p = prompt.lowercase()
        val backup = "backup" in p || "copy" in p || "save kar" in p
        return if (backup) {
            VfxCodeProject(title, "bash", "Bash", listOf(VfxCodeFile("backup.sh", fill(BASH_BACKUP, title))),
                listOf("Ek folder ki saari files timestamp wale backup folder me copy", "Purane backups gin ke batata hai", "Galti se kuch delete hua toh yahin se milega"),
                "Terminal me chalao:  bash backup.sh  (pehle ek baar: chmod +x backup.sh)")
        } else {
            VfxCodeProject(title, "bash", "Bash", listOf(VfxCodeFile("sysinfo.sh", fill(BASH_INFO, title))),
                listOf("Phone/PC ki info ek nazar me: time, name, disk, files", "Seekhne ke liye sabse chhota useful script", "Apne commands jodna easy"),
                "Terminal me chalao:  bash sysinfo.sh  (pehle ek baar: chmod +x sysinfo.sh)")
        }
    }

    private fun javaProject(prompt: String, title: String): VfxCodeProject =
        VfxCodeProject(title, "java", "Java", listOf(VfxCodeFile("MarksCalculator.java", fill(JAVA_MARKS, title))),
            listOf("Console marks calculator with subjects loop", "Total, percentage and grade", "Scanner input — proper Java seekhne ke liye best start"),
            "Terminal me chalao:  javac MarksCalculator.java  phir  java MarksCalculator")

    private fun kotlinProject(prompt: String, title: String): VfxCodeProject =
        VfxCodeProject(title, "kotlin", "Kotlin / Android", listOf(
            VfxCodeFile("MainActivity.kt", fill(KOTLIN_MAIN, title)),
            VfxCodeFile("HOW_TO_USE.txt", "Ye ek Android Activity ka code hai (Jetpack Compose counter app).\n\nFull app banane ke 2 raste:\n1. Android Studio me naya project banao (Empty Activity), phir is file ka code apni MainActivity.kt me paste kar do.\n2. Ya studio se 'Send to AI chat' dabao — coding agent poora project bana ke yahin preview de dega.\n")
        ), listOf("Ek working Compose counter app code", "Material3 design, phone pe perfect", "Poora project chahiye toh agent se banwa sakte ho"),
            "Ye code snippet hai — Android Studio project me paste karo, ya Send to AI chat se poora app banwao")

    // ================================================================== templates

    private const val PY_CALC = """
# %%TITLE%%
# Chhota calculator — terminal me chalao:  python3 calculator.py

def calc(a, op, b):
    if op in ('+', 'add'):
        return a + b
    if op in ('-', 'sub'):
        return a - b
    if op in ('*', 'x', 'mul'):
        return a * b
    if op in ('/', 'div'):
        if b == 0:
            return 'Error: 0 se divide nahi hota!'
        return a / b
    return 'Pata nahi ye kaunsa operation hai'


print('=== %%TITLE%% Calculator ===')
history = []

while True:
    try:
        a = float(input('Pehli number: '))
        op = input('Operation (+ - * /): ').strip()
        b = float(input('Doosri number: '))
    except ValueError:
        print('Number likho bhai, letters nahi chalte!')
        continue

    result = calc(a, op, b)
    print('=', result)
    history.append(str(a) + ' ' + op + ' ' + str(b) + ' = ' + str(result))

    more = input('Aur hisab karna hai? (ha/na): ').strip().lower()
    if more != 'ha':
        break

print()
print('--- History ---')
for i, h in enumerate(history, 1):
    print(str(i) + '. ' + h)
print('Bye!')
"""

    private const val PY_GUESS = """
# %%TITLE%%
# Number guessing game — terminal me chalao:  python3 guess_game.py
import random

print('=== %%TITLE%% ===')
print('Main 1 se 100 ke beech ek number sochta hoon. Tumhe guess karna hai!')

level = input('Difficulty chuno — easy / medium / hard: ').strip().lower()
chances = {'easy': 10, 'medium': 7, 'hard': 5}
max_tries = chances.get(level, 7)

secret = random.randint(1, 100)
print('Tumhare paas ' + str(max_tries) + ' chances hain. Good luck!')

for turn in range(1, max_tries + 1):
    try:
        guess = int(input('Chance ' + str(turn) + '/' + str(max_tries) + ' — tumhara andaza: '))
    except EOFError:
        print()
        break
    except ValueError:
        print('Number likho!')
        continue
    if guess == secret:
        print('SAHI JAWAB! Number tha ' + str(secret) + ', sirf ' + str(turn) + ' chance me!')
        break
    elif guess < secret:
        print('Thoda bada socho (too low)')
    else:
        print('Thoda chhota socho (too high)')
else:
    print('Chances khatam! Sahi number tha: ' + str(secret))
"""

    private const val PY_TODO = """
# %%TITLE%%
# Todo list — terminal me chalao:  python3 todo.py
import json
import os

FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'tasks.json')


def load():
    if os.path.exists(FILE):
        with open(FILE, 'r', encoding='utf-8') as f:
            return json.load(f)
    return []


def save(tasks):
    with open(FILE, 'w', encoding='utf-8') as f:
        json.dump(tasks, f, ensure_ascii=False, indent=2)


def show(tasks):
    if not tasks:
        print('(koi task nahi hai — pehle add karo)')
        return
    for i, t in enumerate(tasks, 1):
        mark = '[x]' if t['done'] else '[ ]'
        print(str(i) + '. ' + mark + ' ' + t['text'])


tasks = load()
print('=== %%TITLE%% ===')

while True:
    print()
    print('1) Add task   2) List   3) Done mark karo   4) Delete   5) Exit')
    choice = input('Kya karna hai? ').strip()
    if choice == '1':
        text = input('Task likho: ').strip()
        if text:
            tasks.append({'text': text, 'done': False})
            save(tasks)
            print('Add ho gaya!')
    elif choice == '2':
        show(tasks)
    elif choice == '3':
        show(tasks)
        try:
            n = int(input('Kaunsa number done mark karun? '))
            tasks[n - 1]['done'] = True
            save(tasks)
        except (ValueError, IndexError):
            print('Sahi number daalo!')
    elif choice == '4':
        show(tasks)
        try:
            n = int(input('Kaunsa number delete karun? '))
            gone = tasks.pop(n - 1)
            save(tasks)
            print('Delete: ' + gone['text'])
        except (ValueError, IndexError):
            print('Sahi number daalo!')
    elif choice == '5':
        print('Bye!')
        break
    else:
        print('1 se 5 ke beech chuno.')
"""

    private const val PY_PASSWORD = """
# %%TITLE%%
# Password generator + strength checker — python3 password_gen.py
import random
import string

LOWER = string.ascii_lowercase
UPPER = string.ascii_uppercase
DIGITS = string.digits
SYMBOLS = '!@#%%D%%%^&*?'


def make_password(length):
    pool = LOWER + UPPER + DIGITS + SYMBOLS
    # har type se kam se kam 1 character pakka
    chars = [random.choice(LOWER), random.choice(UPPER), random.choice(DIGITS), random.choice(SYMBOLS)]
    while len(chars) < length:
        chars.append(random.choice(pool))
    random.shuffle(chars)
    return ''.join(chars)


def strength(pw):
    score = 0
    if len(pw) >= 8:
        score += 1
    if len(pw) >= 12:
        score += 1
    if any(c.islower() for c in pw) and any(c.isupper() for c in pw):
        score += 1
    if any(c.isdigit() for c in pw):
        score += 1
    if any(c in SYMBOLS for c in pw):
        score += 1
    return ['Bahut kamzor', 'Kamzor', 'Theek hai', 'Strong', 'Bahut strong', 'Ekdam bulletproof'][score]


print('=== %%TITLE%% ===')
try:
    length = int(input('Kitne characters ka password? (kam se kam 8): '))
except ValueError:
    length = 12
length = max(8, length)

pw = make_password(length)
print('Tumhara password: ' + pw)
print('Strength: ' + strength(pw))
print()
print('Tip: ye password kahin likh ke mat rakho, password manager use karo.')
"""

    private const val PY_MARKS = """
# %%TITLE%%
# Marks calculator — python3 marks_calculator.py

def grade(pct):
    if pct >= 90:
        return 'A+'
    if pct >= 80:
        return 'A'
    if pct >= 70:
        return 'B'
    if pct >= 60:
        return 'C'
    if pct >= 50:
        return 'D'
    if pct >= 33:
        return 'E (pass)'
    return 'Fail'


print('=== %%TITLE%% ===')
print('Subjects ke naam likho, marks daalo. Khatam karne ke liye naam ki jagah khaali chhod do.')
print()

subjects = []
while True:
    name = input('Subject ka naam (khaali = khatam): ').strip()
    if not name:
        break
    try:
        marks = float(input('  ' + name + ' me kitne marks? '))
    except ValueError:
        print('  Number likho!')
        continue
    subjects.append((name, marks))

if not subjects:
    print('Koi subject add nahi kiya!')
else:
    total = sum(m for _, m in subjects)
    highest = max(subjects, key=lambda s: s[1])
    pct = total / len(subjects)
    print()
    print('--- Result ---')
    for name, m in subjects:
        print(name + ': ' + str(m))
    print('Total: ' + str(total) + ' / ' + str(len(subjects) * 100))
    print('Percentage: ' + format(pct, '.1f') + '%')
    print('Grade: ' + grade(pct))
    print('Top subject: ' + highest[0] + ' (' + str(highest[1]) + ')')
"""

    private const val PY_QUIZ = """
# %%TITLE%%
# Quiz game — python3 quiz_game.py
import random

QUESTIONS = [
    ('India ki capital kya hai?', ['Delhi', 'Mumbai', 'Kolkata', 'Jaipur'], 0),
    ('Pani ka chemical formula kya hai?', ['CO2', 'H2O', 'O2', 'NaCl'], 1),
    ('2 + 2 x 3 = ?', ['12', '8', '10', '6'], 1),
    ('Computer ka dimaag kise kehte hain?', ['RAM', 'Monitor', 'CPU', 'Keyboard'], 2),
    ('Ek saal me kitne din hote hain (leap year me)?', ['365', '366', '364', '367'], 1),
    ('Suraj kis disha se ugta hai?', ['Paschim', 'Poorab', 'Uttar', 'Dakshin'], 1),
]


def main():
    print('=== %%TITLE%% ===')
    qs = QUESTIONS[:]
    random.shuffle(qs)
    score = 0
    for i, (q, options, answer) in enumerate(qs, 1):
        print()
        print('Q' + str(i) + '. ' + q)
        for j, opt in enumerate(options, 1):
            print('   ' + str(j) + ') ' + opt)
        try:
            pick = int(input('Tumhara jawab (1-4): ')) - 1
        except EOFError:
            print()
            break
        except ValueError:
            pick = -1
        if pick == answer:
            print('Sahi jawab! +1')
            score += 1
        else:
            print('Galat! Sahi jawab tha: ' + options[answer])
    print()
    print('Tumhara score: ' + str(score) + '/' + str(len(qs)))
    if score == len(qs):
        print('FULL MARKS! Genius ho!')
    elif score >= len(qs) // 2:
        print('Badia khele!')
    else:
        print('Koi baat nahi, practice se ho jayega!')


main()
"""

    private const val PY_EXPENSE = """
# %%TITLE%%
# Expense tracker — python3 expense_tracker.py
import json
import os
from collections import defaultdict

FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'expenses.json')


def load():
    if os.path.exists(FILE):
        with open(FILE, 'r', encoding='utf-8') as f:
            return json.load(f)
    return []


def save(items):
    with open(FILE, 'w', encoding='utf-8') as f:
        json.dump(items, f, ensure_ascii=False, indent=2)


items = load()
print('=== %%TITLE%% ===')

while True:
    print()
    print('1) Kharcha add karo   2) List dekho   3) Total   4) Exit')
    choice = input('Kya karna hai? ').strip()
    if choice == '1':
        name = input('Kis cheez pe kharcha? ').strip()
        try:
            amount = float(input('Kitne rupaye? '))
        except ValueError:
            print('Number likho!')
            continue
        cat = input('Category (khana / travel / padhai / misc): ').strip() or 'misc'
        items.append({'name': name, 'amount': amount, 'category': cat})
        save(items)
        print('Add ho gaya!')
    elif choice == '2':
        if not items:
            print('(abhi koi kharcha nahi)')
        for i, it in enumerate(items, 1):
            print(str(i) + '. ' + it['name'] + ' — Rs ' + str(it['amount']) + ' (' + it['category'] + ')')
    elif choice == '3':
        total = sum(it['amount'] for it in items)
        by_cat = defaultdict(float)
        for it in items:
            by_cat[it['category']] += it['amount']
        print('Total kharcha: Rs ' + str(total))
        for cat, amt in by_cat.items():
            print('  ' + cat + ': Rs ' + str(amt))
    elif choice == '4':
        print('Bye! Paisa sambhal ke!')
        break
    else:
        print('1 se 4 ke beech chuno.')
"""

    private const val PY_CHATBOT = """
# %%TITLE%%
# Chhota sa chatbot (bina internet, bina library) — python3 chatbot.py
import datetime


def reply(text, name):
    t = text.lower().strip()
    if t in ('hi', 'hello', 'hey', 'namaste'):
        return 'Namaste ' + name + '! Main tumhari kya help kar sakta hoon?'
    if 'time' in t:
        now = datetime.datetime.now()
        return 'Abhi time hai: ' + now.strftime('%I:%M %p')
    if 'date' in t or 'din' in t:
        return 'Aaj ki tareekh: ' + datetime.date.today().strftime('%d %B %Y')
    if 'naam' in t or 'name' in t:
        return 'Mera naam VFX Bot hai. Tumhara naam ' + name + ' hai, sahi?'
    if 'kaise ho' in t or 'kaisa hai' in t:
        return 'Main ekdum badhiya! Tum sunao, sab theek?'
    if 'bye' in t or 'alvida' in t:
        return 'Bye ' + name + '! Phir milenge.'
    if 'joke' in t:
        return 'Teacher: Homework kyun nahi kiya? Student: Sir, light gayi thi. Teacher: Toh mombatti jala lete. Student: Machis nahi mili. Teacher: Kyun? Student: Pooja ghar me thi. Teacher: Pooja ghar kyun gayi? Student: Nahaya nahi tha isliye!'
    return 'Hmm, ye mujhe nahi pata. time, date, joke ya naam poochh ke dekho!'


def main():
    print('=== %%TITLE%% ===')
    print('Answers english/hindi dono me chalenge. Band karne ke liye: bye')
    name = input('Tumhara naam? ').strip() or 'dost'
    while True:
        try:
            msg = input(name + ': ')
        except EOFError:
            break
        ans = reply(msg, name)
        print('Bot: ' + ans)
        if ans.startswith('Bye'):
            break


main()
"""

    private const val PY_TOOLKIT = """
# %%TITLE%%
# All-in-one toolkit — python3 toolkit.py
import random
import string


def calculator():
    try:
        a = float(input('Pehli number: '))
        op = input('Operation (+ - * /): ').strip()
        b = float(input('Doosri number: '))
    except ValueError:
        print('Number likho!')
        return
    if op == '+':
        print('=', a + b)
    elif op == '-':
        print('=', a - b)
    elif op == '*':
        print('=', a * b)
    elif op == '/':
        print('=', a / b if b != 0 else '0 se divide nahi hota')
    else:
        print('Pata nahi ye operation!')


def guess_game():
    secret = random.randint(1, 50)
    print('1 se 50 ke beech number guess karo, 7 chances hain.')
    for turn in range(1, 8):
        try:
            g = int(input('Chance ' + str(turn) + ': '))
        except ValueError:
            continue
        if g == secret:
            print('SAHI! Number tha ' + str(secret))
            return
        print('Bada socho' if g < secret else 'Chhota socho')
    print('Khatam! Number tha ' + str(secret))


def password_gen():
    length = 12
    try:
        length = max(8, int(input('Length (default 12): ') or '12'))
    except ValueError:
        pass
    pool = string.ascii_letters + string.digits + '!@#%%D%%%^&*'
    print('Password: ' + ''.join(random.choice(pool) for _ in range(length)))


def marks():
    total = 0.0
    count = 0
    while True:
        raw = input('Marks likho (khatam karne ke liye khaali chhod do): ').strip()
        if not raw:
            break
        try:
            total += float(raw)
            count += 1
        except ValueError:
            print('Number likho!')
    if count:
        print('Total: ' + str(total) + '  Percentage: ' + format(total / count, '.1f') + '%')


print('=== %%TITLE%% ===')
while True:
    print()
    print('1) Calculator   2) Guess game   3) Password banao   4) Marks average   5) Exit')
    c = input('Kya chalana hai? ').strip()
    if c == '1':
        calculator()
    elif c == '2':
        guess_game()
    elif c == '3':
        password_gen()
    elif c == '4':
        marks()
    elif c == '5':
        print('Bye!')
        break
    else:
        print('1 se 5 ke beech chuno.')
"""

    // ------------------------------------------------------------------ Node.js

    private const val NODE_SERVER = """
// %%TITLE%% — bina kisi library ke Node.js server. Chalao: node server.js
const http = require('http');

const PORT = 3000;

const server = http.createServer(function (req, res) {
  const url = new URL(req.url, 'http://localhost');
  res.setHeader('Access-Control-Allow-Origin', '*');

  if (url.pathname === '/') {
    res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
    res.end('<h1>%%TITLE%%</h1><p>Server chal raha hai!</p><p>Try karo: <a href="/api/time">/api/time</a></p>');
  } else if (url.pathname === '/api/time') {
    res.writeHead(200, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ time: new Date().toISOString() }));
  } else if (url.pathname === '/api/echo') {
    const msg = url.searchParams.get('msg') || 'kuch nahi bheja';
    res.writeHead(200, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ echo: msg }));
  } else if (url.pathname === '/api/info') {
    res.writeHead(200, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ app: '%%TITLE%%', node: process.version, uptimeSeconds: Math.round(process.uptime()) }));
  } else {
    res.writeHead(404, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ error: 'Route nahi mila: ' + url.pathname }));
  }
});

server.listen(PORT, function () {
  console.log('%%TITLE%% chal raha hai: http://localhost:' + PORT);
});
"""

    private const val NODE_TODO = """
// %%TITLE%% — todo CLI. Chalao: node todo.js add "Doodh lana"  phir  node todo.js list
const fs = require('fs');
const path = require('path');

const FILE = path.join(__dirname, 'todos.json');

function load() {
  if (fs.existsSync(FILE)) {
    return JSON.parse(fs.readFileSync(FILE, 'utf8'));
  }
  return [];
}

function save(tasks) {
  fs.writeFileSync(FILE, JSON.stringify(tasks, null, 2));
}

function show(tasks) {
  if (tasks.length === 0) {
    console.log('(koi task nahi hai)');
    return;
  }
  tasks.forEach(function (t, i) {
    console.log((i + 1) + '. ' + (t.done ? '[x]' : '[ ]') + ' ' + t.text);
  });
}

const cmd = process.argv[2];
const arg = process.argv.slice(3).join(' ');
const tasks = load();

if (cmd === 'add') {
  if (!arg) { console.log('Use: node todo.js add "Task ka naam"'); process.exit(1); }
  tasks.push({ text: arg, done: false });
  save(tasks);
  console.log('Add ho gaya: ' + arg);
} else if (cmd === 'list') {
  show(tasks);
} else if (cmd === 'done') {
  const n = parseInt(arg, 10);
  if (tasks[n - 1]) { tasks[n - 1].done = true; save(tasks); console.log('Done mark kar diya!'); }
  else console.log('Sahi number daalo. Pehle list dekho: node todo.js list');
} else if (cmd === 'delete') {
  const n = parseInt(arg, 10);
  if (tasks[n - 1]) { console.log('Delete: ' + tasks.splice(n - 1, 1)[0].text); save(tasks); }
  else console.log('Sahi number daalo. Pehle list dekho: node todo.js list');
} else {
  console.log('%%TITLE%% — Todo');
  console.log('Commands:');
  console.log('  node todo.js add "Task likho"');
  console.log('  node todo.js list');
  console.log('  node todo.js done 2');
  console.log('  node todo.js delete 1');
}
"""

    private const val NODE_CALC = """
// %%TITLE%% — Node.js calculator. Chalao: node calculator.js 12 + 30
const a = parseFloat(process.argv[2]);
const op = process.argv[3];
const b = parseFloat(process.argv[4]);

function fail(msg) {
  console.log(msg);
  console.log('Example: node calculator.js 12 + 30');
  process.exit(1);
}

if (Number.isNaN(a) || Number.isNaN(b) || !op) {
  fail('Teeno cheezein chahiye: number, operation, number');
}

let result;
if (op === '+' || op === 'add') result = a + b;
else if (op === '-' || op === 'sub') result = a - b;
else if (op === '*' || op === 'x' || op === 'mul') result = a * b;
else if (op === '/' || op === 'div') {
  if (b === 0) fail('Error: 0 se divide nahi hota!');
  result = a / b;
} else {
  fail('Operation samajh nahi aaya: ' + op + '  (+ - * / use karo)');
}

console.log(a + ' ' + op + ' ' + b + ' = ' + result);
"""

    private const val NODE_TOOLKIT = """
// %%TITLE%% — ek file, kai commands. Bina argument chalao toh help dikhegi.
function help() {
  console.log('%%TITLE%% — Node.js toolkit');
  console.log('Commands:');
  console.log('  node toolkit.js calc 12 + 30');
  console.log('  node toolkit.js guess 25        (1-50 me guess, sahi number 38 hai, dhoondho!)');
  console.log('  node toolkit.js time');
  console.log('  node toolkit.js password 16');
}

const cmd = process.argv[2];

if (cmd === 'calc') {
  const a = parseFloat(process.argv[3]);
  const op = process.argv[4];
  const b = parseFloat(process.argv[5]);
  let r;
  if (op === '+') r = a + b;
  else if (op === '-') r = a - b;
  else if (op === '*') r = a * b;
  else if (op === '/') r = b === 0 ? '0 se divide nahi hota' : a / b;
  else r = 'Operation galat hai (+ - * /)';
  console.log(a + ' ' + op + ' ' + b + ' = ' + r);
} else if (cmd === 'guess') {
  const secret = 38;
  const g = parseInt(process.argv[3], 10);
  if (Number.isNaN(g)) console.log('Guess number bhejo: node toolkit.js guess 25');
  else if (g === secret) console.log('SAHI JAWAB! Number tha ' + secret);
  else console.log(g + (g < secret ? ' bahut chhota hai, bada socho' : ' bahut bada hai, chhota socho'));
} else if (cmd === 'time') {
  const now = new Date();
  console.log('Time: ' + now.toLocaleTimeString());
  console.log('Date: ' + now.toDateString());
} else if (cmd === 'password') {
  const len = Math.max(8, parseInt(process.argv[3], 10) || 12);
  const pool = 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!@#%%D%%%^&*';
  let pw = '';
  for (let i = 0; i < len; i++) pw += pool[Math.floor(Math.random() * pool.length)];
  console.log('Password: ' + pw);
} else {
  help();
}
"""

    // ------------------------------------------------------------------ HTML

    private const val HTML_CALC = """
<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>%%TITLE%%</title>
<style>
 body{margin:0;min-height:100vh;background:#0b1020;color:#f8fafc;font-family:system-ui,sans-serif;display:flex;flex-direction:column;align-items:center;padding:24px 14px}
 h1{color:#38bdf8;margin:6px 0 14px;font-size:22px}
 #display{background:#1e293b;width:min(340px,92vw);border-radius:14px;padding:18px;font-size:34px;text-align:right;min-height:44px;word-break:break-all}
 .grid{display:grid;grid-template-columns:repeat(4,1fr);gap:10px;margin-top:14px;width:min(340px,92vw)}
 button{height:58px;border:0;border-radius:12px;font-size:20px;background:#334155;color:#fff;cursor:pointer}
 button:active{transform:scale(.95)}
 .op{background:#0284c7}.eq{background:#16a34a}.clr{background:#dc2626}
</style></head><body>
<h1>%%TITLE%%</h1>
<div id="display">0</div>
<div class="grid" id="pad"></div>
<p style="opacity:.6;font-size:13px">Keyboard se bhi type kar sakte ho. Made with VFX AI Studio.</p>
<script>
var cur='0',prev=null,op=null,fresh=true;
var disp=document.getElementById('display');
function show(){disp.textContent=cur;}
function digit(d){cur=(fresh||cur==='0')?d:cur+d;fresh=false;show();}
function setOp(o){if(prev!==null&&!fresh)equals();prev=parseFloat(cur);op=o;fresh=true;}
function equals(){if(op===null||prev===null)return;var b=parseFloat(cur),r;
 if(op==='+')r=prev+b;else if(op==='-')r=prev-b;else if(op==='*')r=prev*b;else r=b===0?NaN:prev/b;
 cur=isNaN(r)?'Error':String(Math.round(r*1e10)/1e10);prev=null;op=null;fresh=true;show();}
function clearAll(){cur='0';prev=null;op=null;fresh=true;show();}
var keys=[['C',clearAll,'clr'],['⌫',function(){cur=cur.length>1?cur.slice(0,-1):'0';show();},''],['%','digitPercent','op'],['÷',function(){setOp('/');},'op'],
['7',function(){digit('7');},''],['8',function(){digit('8');},''],['9',function(){digit('9');},''],['×',function(){setOp('*');},'op'],
['4',function(){digit('4');},''],['5',function(){digit('5');},''],['6',function(){digit('6');},''],['−',function(){setOp('-');},'op'],
['1',function(){digit('1');},''],['2',function(){digit('2');},''],['3',function(){digit('3');},''],['+',function(){setOp('+');},'op'],
['0',function(){digit('0');},''],['.',function(){if(cur.indexOf('.')<0)cur+='.';show();},''],['±',function(){cur=String(-parseFloat(cur));show();},''],['=',equals,'eq']];
var pad=document.getElementById('pad');
keys.forEach(function(k){var b=document.createElement('button');b.textContent=k[0];if(k[2])b.className=k[2];
 b.onclick=function(){if(k[1]==='digitPercent'){cur=String(parseFloat(cur)/100);show();}else k[1]();};pad.appendChild(b);});
document.addEventListener('keydown',function(e){
 if(e.key>='0'&&e.key<='9')digit(e.key);
 else if(e.key==='.')digit('.');
 else if(',+-*/'.indexOf(e.key)>=0)setOp(e.key);
 else if(e.key==='x')setOp('*');
 else if(e.key==='Enter'||e.key==='=')equals();
 else if(e.key==='Escape')clearAll();
 else if(e.key==='Backspace'){cur=cur.length>1?cur.slice(0,-1):'0';show();}
});
show();
</script></body></html>
"""

    private const val HTML_TODO = """
<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>%%TITLE%%</title>
<style>
 body{margin:0;min-height:100vh;background:#0b1020;color:#f8fafc;font-family:system-ui,sans-serif;padding:24px 14px;max-width:560px;margin-left:auto;margin-right:auto}
 h1{color:#4ade80;text-align:center}
 .row{display:flex;gap:8px}
 input{flex:1;padding:13px;border-radius:12px;border:1px solid #334155;background:#1e293b;color:#fff;font-size:16px}
 #add{background:#16a34a;color:#fff;border:0;border-radius:12px;padding:0 20px;font-size:16px;cursor:pointer}
 ul{list-style:none;padding:0;margin-top:16px}
 li{display:flex;align-items:center;gap:10px;background:#1e293b;border-radius:12px;padding:12px 14px;margin-bottom:9px}
 li.done span{text-decoration:line-through;opacity:.55}
 li span{flex:1;word-break:break-word}
 .tick{width:26px;height:26px;border-radius:8px;border:0;background:#334155;color:#fff;cursor:pointer}
 .del{background:#7f1d1d;border:0;border-radius:8px;color:#fff;padding:7px 11px;cursor:pointer}
 .empty{text-align:center;opacity:.55;padding:22px}
</style></head><body>
<h1>%%TITLE%%</h1>
<div class="row"><input id="inp" placeholder="Naya task likho..." maxlength="120"><button id="add">Add</button></div>
<ul id="list"></ul>
<p class="empty" id="empty">List khaali hai. Pehla task add karo!</p>
<p style="text-align:center;opacity:.5;font-size:12px">Tasks is phone me save rehte hain (localStorage). VFX AI Studio.</p>
<script>
var KEY='vfx_todo_tasks';
var tasks=[];
try{tasks=JSON.parse(localStorage.getItem(KEY)||'[]');}catch(e){tasks=[];}
var list=document.getElementById('list'),inp=document.getElementById('inp'),empty=document.getElementById('empty');
function save(){localStorage.setItem(KEY,JSON.stringify(tasks));}
function render(){
 list.innerHTML='';
 tasks.forEach(function(t,i){
  var li=document.createElement('li');if(t.done)li.className='done';
  var tick=document.createElement('button');tick.className='tick';tick.textContent=t.done?'✓':'';
  tick.onclick=function(){tasks[i].done=!tasks[i].done;save();render();};
  var sp=document.createElement('span');sp.textContent=t.text;
  var del=document.createElement('button');del.className='del';del.textContent='Delete';
  del.onclick=function(){tasks.splice(i,1);save();render();};
  li.appendChild(tick);li.appendChild(sp);li.appendChild(del);list.appendChild(li);
 });
 empty.style.display=tasks.length?'none':'block';
}
function addTask(){var v=inp.value.trim();if(!v)return;tasks.unshift({text:v,done:false});inp.value='';save();render();}
document.getElementById('add').onclick=addTask;
inp.addEventListener('keydown',function(e){if(e.key==='Enter')addTask();});
render();
</script></body></html>
"""

    private const val HTML_CLOCK = """
<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>%%TITLE%%</title>
<style>
 body{margin:0;min-height:100vh;background:#0b1020;color:#f8fafc;font-family:system-ui,sans-serif;display:flex;flex-direction:column;align-items:center;padding:28px 14px;text-align:center}
 h1{color:#fbbf24;font-size:20px;margin:4px 0 18px}
 #time{font-size:clamp(44px,13vw,84px);font-weight:800;letter-spacing:2px}
 #date{opacity:.7;margin-top:6px}
 .card{background:#1e293b;border-radius:18px;padding:20px;margin-top:26px;width:min(420px,92vw)}
 #sw{font-size:40px;font-weight:700;font-variant-numeric:tabular-nums}
 button{background:#0284c7;color:#fff;border:0;border-radius:999px;padding:12px 22px;font-size:15px;margin:5px;cursor:pointer}
 button.alt{background:#334155}button.danger{background:#dc2626}
 #laps{text-align:left;max-height:130px;overflow:auto;margin:12px 0 0;padding-left:22px}
</style></head><body>
<h1>%%TITLE%%</h1>
<div id="time">--:--:--</div>
<div id="date"></div>
<div class="card">
 <div style="opacity:.7;font-size:13px;letter-spacing:2px">STOPWATCH</div>
 <div id="sw">00:00.0</div>
 <div>
  <button id="startBtn">Start</button>
  <button id="pauseBtn" class="alt">Pause</button>
  <button id="lapBtn" class="alt">Lap</button>
  <button id="resetBtn" class="danger">Reset</button>
 </div>
 <ol id="laps"></ol>
</div>
<script>
function pad(n){return String(n).padStart(2,'0');}
function tickClock(){var d=new Date();
 document.getElementById('time').textContent=pad(d.getHours())+':'+pad(d.getMinutes())+':'+pad(d.getSeconds());
 document.getElementById('date').textContent=d.toLocaleDateString(undefined,{weekday:'long',day:'numeric',month:'long',year:'numeric'});}
setInterval(tickClock,250);tickClock();
var t0=0,acc=0,running=false,timer=null;
function fmt(ms){var s=ms/1000;var m=Math.floor(s/60);s=s%60;return pad(m)+':'+s.toFixed(1).padStart(4,'0');}
function draw(){document.getElementById('sw').textContent=fmt(acc+(running?performance.now()-t0:0));}
document.getElementById('startBtn').onclick=function(){if(!running){running=true;t0=performance.now();timer=setInterval(draw,50);}};
document.getElementById('pauseBtn').onclick=function(){if(running){acc+=performance.now()-t0;running=false;clearInterval(timer);draw();}};
document.getElementById('resetBtn').onclick=function(){running=false;acc=0;clearInterval(timer);document.getElementById('laps').innerHTML='';draw();};
document.getElementById('lapBtn').onclick=function(){var li=document.createElement('li');li.textContent=fmt(acc+(running?performance.now()-t0:0));document.getElementById('laps').appendChild(li);};
draw();
</script></body></html>
"""

    private const val HTML_PORTFOLIO = """
<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>%%TITLE%%</title>
<style>
 body{margin:0;background:#0b1020;color:#f8fafc;font-family:system-ui,sans-serif;line-height:1.55}
 .wrap{max-width:760px;margin:0 auto;padding:28px 18px 60px}
 .hero{text-align:center;padding:36px 0 22px}
 .avatar{width:110px;height:110px;border-radius:50%;background:linear-gradient(135deg,#38bdf8,#a78bfa);margin:0 auto 16px;display:flex;align-items:center;justify-content:center;font-size:44px;font-weight:800;color:#0b1020}
 h1{margin:6px 0;font-size:34px}
 .tag{color:#38bdf8;font-size:17px}
 p{opacity:.85}
 h2{margin:34px 0 12px;font-size:22px;color:#38bdf8}
 .chips{display:flex;flex-wrap:wrap;gap:9px}
 .chip{background:#1e293b;border:1px solid #334155;border-radius:999px;padding:8px 16px;font-size:14px}
 .grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(210px,1fr));gap:14px}
 .card{background:#1e293b;border-radius:16px;padding:18px}
 .card b{display:block;margin-bottom:6px;font-size:16px}
 .card p{margin:0;font-size:14px;opacity:.75}
 footer{text-align:center;opacity:.55;font-size:13px;margin-top:44px}
</style></head><body>
<div class="wrap">
 <div class="hero">
  <div class="avatar">%%TITLE%%</div>
  <h1>%%TITLE%%</h1>
  <div class="tag">Creator · Learner · Dreamer</div>
  <p>Namaste! Main ek creative insaan hoon jo nayi cheezein banana pasand karta hai — apps, videos, games aur digital art. Ye meri chhoti si pehchan hai. ✦</p>
 </div>
 <h2>Skills</h2>
 <div class="chips">
  <span class="chip">Video Editing</span><span class="chip">Coding</span><span class="chip">AI Tools</span><span class="chip">Design</span><span class="chip">Content Creation</span>
 </div>
 <h2>Projects</h2>
 <div class="grid">
  <div class="card"><b>🎬 VFX Videos</b><p>Baarish, aag aur galaxy themes par chhoti animated videos aur effects.</p></div>
  <div class="card"><b>🎵 Music</b><p>Apne gaane, apni dhun — lyrics se audio tak sab khud banata hoon.</p></div>
  <div class="card"><b>🎮 Games</b><p>Phone aur browser me chalne wale chhote mazedaar games.</p></div>
 </div>
 <h2>Connect</h2>
 <p>Kaam pasand aaye toh bas hello bol dena. Nayi cheezein seekhne aur banane ka junoon hi meri sabse badi skill hai.</p>
 <footer>Made with pride · %%TITLE%% · VFX AI Studio</footer>
</div>
</body></html>
"""

    private const val HTML_LANDING = """
<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>%%TITLE%%</title>
<style>
 body{margin:0;background:#0b1020;color:#f8fafc;font-family:system-ui,sans-serif;line-height:1.55}
 .wrap{max-width:820px;margin:0 auto;padding:26px 18px 70px;text-align:center}
 .badge{display:inline-block;background:#1e293b;border:1px solid #38bdf8;color:#38bdf8;border-radius:999px;padding:6px 16px;font-size:13px}
 h1{font-size:clamp(30px,7vw,52px);margin:18px 0 10px;line-height:1.15}
 h1 span{color:#38bdf8}
 p.lead{opacity:.8;font-size:18px;max-width:560px;margin:0 auto}
 .cta{background:#0284c7;color:#fff;border:0;border-radius:999px;padding:15px 34px;font-size:17px;font-weight:700;margin-top:24px;cursor:pointer}
 .grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(210px,1fr));gap:14px;margin-top:44px;text-align:left}
 .card{background:#1e293b;border-radius:16px;padding:20px}
 .card b{display:block;font-size:17px;margin-bottom:7px}
 .card p{margin:0;opacity:.75;font-size:14px}
 footer{opacity:.5;font-size:13px;margin-top:48px}
</style></head><body>
<div class="wrap">
 <div class="badge">✦ Naya aur khaas</div>
 <h1>%%TITLE%%<br><span>jo sabko pasand aayega</span></h1>
 <p class="lead">Ekdum simple, tez aur sundar. Bina jhanjhat ke wahi cheez jo tum chahte ho — phone, PC, sab jagah chalegi.</p>
 <button class="cta" onclick="document.getElementById('features').scrollIntoView({behavior:'smooth'})">Aur jaano ↓</button>
 <div class="grid" id="features">
  <div class="card"><b>⚡ Super Fast</b><p>Ek file me sab kuch, load hote hi ready. Koi wait nahi, koi jhanjhat nahi.</p></div>
  <div class="card"><b>📱 Har device pe</b><p>Phone ho ya computer — design apne aap adjust ho jata hai.</p></div>
  <div class="card"><b>🎨 Sundar Design</b><p>Dark premium look jo dekhte hi impress kare.</p></div>
 </div>
 <footer>%%TITLE%% · Made with VFX AI Studio</footer>
</div>
</body></html>
"""

    private const val HTML_APP = """
<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>%%TITLE%%</title>
<style>
 body{margin:0;min-height:100vh;background:#0b1020;color:#f8fafc;font-family:system-ui,sans-serif;display:flex;flex-direction:column;align-items:center;padding:26px 16px;transition:background .3s,color .3s}
 body.light{background:#f1f5f9;color:#0f172a}
 h1{color:#38bdf8;margin:4px 0 16px;text-align:center;font-size:24px}
 .card{background:rgba(100,116,139,.18);border-radius:18px;padding:20px;width:min(420px,92vw);text-align:center;margin-bottom:16px}
 input{padding:12px;border-radius:12px;border:1px solid #475569;background:transparent;color:inherit;font-size:16px;width:70%}
 button{background:#0284c7;color:#fff;border:0;border-radius:999px;padding:12px 22px;font-size:15px;margin:6px;cursor:pointer}
 #count{font-size:52px;font-weight:800;margin:8px 0}
 #msg{font-size:18px;min-height:26px}
</style></head><body>
<h1>%%TITLE%%</h1>
<div class="card">
 <input id="name" placeholder="Apna naam likho...">
 <div style="margin-top:10px"><button id="greet">Hello bolo</button></div>
 <div id="msg"></div>
</div>
<div class="card">
 <div style="opacity:.7;font-size:13px;letter-spacing:2px">COUNTER</div>
 <div id="count">0</div>
 <button id="minus">−</button>
 <button id="plus">+</button>
 <button id="reset">Reset</button>
</div>
<div class="card">
 <button id="theme">☀️ Light / 🌙 Dark theme</button>
</div>
<p style="opacity:.55;font-size:12px">Ye ek shuruaat hai — apne idea ke hisab se isme sections jodo! · VFX AI Studio</p>
<script>
var n=0;
var countEl=document.getElementById('count');
function draw(){countEl.textContent=n;}
document.getElementById('plus').onclick=function(){n++;draw();};
document.getElementById('minus').onclick=function(){n--;draw();};
document.getElementById('reset').onclick=function(){n=0;draw();};
document.getElementById('greet').onclick=function(){
 var name=document.getElementById('name').value.trim();
 document.getElementById('msg').textContent=name?('Hello, '+name+'! Welcome to %%TITLE%%'):'Pehle naam likho upar!';
};
document.getElementById('theme').onclick=function(){document.body.classList.toggle('light');};
draw();
</script></body></html>
"""

    // %%D%% becomes a dollar sign at the end, so Kotlin templates stay happy with Bash $variables.
    private const val BASH_INFO = """
#!/usr/bin/env bash
# %%TITLE%% — system info script. Chalao: bash sysinfo.sh
echo "==============================================="
echo "   %%TITLE%% — System Info"
echo "==============================================="
echo "Time/Date : %%D%%(date '+%d %b %Y, %I:%M %p')"
echo "Naam      : %%D%%(whoami)"
echo "Host      : %%D%%(hostname 2>/dev/null || echo phone)"
echo "Home      : %%D%%HOME"
echo "Shell     : %%D%%SHELL"
echo ""
echo "--- Disk space ---"
df -h %%D%%HOME 2>/dev/null | head -n 3
echo ""
echo "--- Home folder ki files (pehli 15) ---"
ls -1 %%D%%HOME | head -n 15
echo ""
echo "Done! Apne hisab se isme aur commands jod sakte ho."
"""

    private const val BASH_BACKUP = """
#!/usr/bin/env bash
# %%TITLE%% — folder backup script. Chalao: bash backup.sh [folder]
set -e
SOURCE="%%D%%{1:-%%D%%HOME}"
STAMP=%%D%%(date +%Y%m%d-%H%M%S)
DEST="%%D%%HOME/backup-%%D%%STAMP"
mkdir -p "%%D%%DEST"
echo "Backup le raha hoon: %%D%%SOURCE -> %%D%%DEST"
cp -r "%%D%%SOURCE"/. "%%D%%DEST"/ 2>/dev/null || cp -r "%%D%%SOURCE" "%%D%%DEST"/
echo "Ho gaya! Backup yahan hai: %%D%%DEST"
"""

    private const val JAVA_MARKS = """
// %%TITLE%%
// Console marks calculator (Java). Compile: javac MarksCalculator.java  Run: java MarksCalculator
import java.util.ArrayList;
import java.util.Scanner;

public class MarksCalculator {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        ArrayList<String> names = new ArrayList<>();
        ArrayList<Double> marks = new ArrayList<>();

        System.out.println("=== %%TITLE%% ===");
        System.out.println("Subject ka naam likho, marks daalo. Khatam karne ke liye khaali chhod do.");
        while (true) {
            System.out.print("Subject: ");
            String name = sc.nextLine().trim();
            if (name.isEmpty()) break;
            System.out.print("  Marks: ");
            try {
                double m = Double.parseDouble(sc.nextLine().trim());
                names.add(name);
                marks.add(m);
            } catch (NumberFormatException e) {
                System.out.println("  Number likho!");
            }
        }

        if (marks.isEmpty()) {
            System.out.println("Koi subject add nahi kiya!");
            return;
        }

        double total = 0;
        double top = Double.MIN_VALUE;
        String topName = "";
        for (int i = 0; i < marks.size(); i++) {
            total += marks.get(i);
            if (marks.get(i) > top) { top = marks.get(i); topName = names.get(i); }
            System.out.println(names.get(i) + ": " + marks.get(i));
        }
        double pct = total / marks.size();
        String grade = pct >= 90 ? "A+" : pct >= 80 ? "A" : pct >= 70 ? "B" : pct >= 60 ? "C" : pct >= 50 ? "D" : pct >= 33 ? "E (pass)" : "Fail";
        System.out.println("Total: " + total + " / " + (marks.size() * 100));
        System.out.println("Percentage: " + pct + "%");
        System.out.println("Grade: " + grade);
        System.out.println("Top subject: " + topName + " (" + top + ")");
        sc.close();
    }
}
"""

    private const val KOTLIN_MAIN = """
// %%TITLE%% — Jetpack Compose counter app (Android Activity)
// Pura project chahiye? Studio me "Send to AI chat" dabao, agent bana dega.
package com.example.vfxapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    CounterApp()
                }
            }
        }
    }
}

@Composable
fun CounterApp() {
    var count by remember { mutableIntStateOf(0) }
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("%%TITLE%%")
        Spacer(modifier = Modifier.height(16.dp))
        Text("Count: " + count)
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = { count++ }) { Text("Tap karo!") }
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { count = 0 }) { Text("Reset") }
    }
}
"""
}
