package ru.fidenta.contour

import kotlinx.serialization.*
import kotlinx.serialization.json.*

@Serializable
internal data class Ticket(
    val id: Int,
    val title: String,
    var stage: Int = 0,
    var worker: String? = null,
    var due: Long? = null,
    var high: Boolean = false,
    val events: MutableList<String> = mutableListOf(),
)

@Serializable internal data class Message(val who: Int, val text: String, val time: String? = null)

@Serializable
internal data class Lead(
    val id: Int,
    val kind: Int,
    val note: String = "",
    val linked: Boolean = false,
    var stage: Int = 0,
)

@Serializable
internal class Local(
    var role: Int = 0,
    var pinned: Boolean = false,
    var tOwnerChat: Boolean = false,
    val contacts: MutableList<Lead> = mutableListOf(),
    val serviceTickets: MutableList<Ticket> =
        mutableListOf(
            Ticket(
                312,
                "Не работает кондиционер",
                events = mutableListOf("Арендатор · Заявка создана"),
            ),
            Ticket(
                311,
                "Отрегулировать входную дверь",
                2,
                "Техник смены",
                events =
                    mutableListOf(
                        "Арендатор · Заявка создана",
                        "Техник смены · Доводчик отрегулирован",
                    ),
            ),
        ),
    val ownerThread: MutableList<Message> =
        mutableListOf(
            Message(3, "Когда будет отчёт?"),
            Message(1, "Отчёт уже доступен в кабинете."),
        ),
    val tenantThread: MutableList<Message> =
        mutableListOf(
            Message(4, "Мастер сможет подойти после обеда?"),
            Message(2, "Да, после 14 часов."),
        ),
)

@Serializable internal data class Snapshot(val version: Int, val content: Local)

private val codec = Json { encodeDefaults = true }
internal val roles =
    listOf("Директор", "Управляющий", "Диспетчер", "Собственник", "Арендатор", "Гость")
internal val tabs =
    listOf(
            "home objects tickets analytics finance contracts team reports leads",
            "home objects tickets tenants contracts chat leads",
            "home tickets chat objects team",
            "home objects reports finance contracts chat",
            "home tickets bills chat contracts",
            "home objects leads saved",
        )
        .map { it.split(" ") }
private val names =
    mapOf(
        "home" to "Главная",
        "objects" to "Объекты",
        "tickets" to "Заявки",
        "reports" to "Отчёты",
        "analytics" to "Аналитика",
        "finance" to "Финансы",
        "contracts" to "Договоры",
        "team" to "Команда",
        "tenants" to "Арендаторы",
        "chat" to "Сообщения",
        "bills" to "Счета",
        "leads" to "Обращения",
        "saved" to "Избранное",
        "more" to "Меню",
        "roles" to "Сменить роль",
        "ticket" to "Карточка заявки",
        "reset" to "Сбросить демо?",
        "request" to "Обращение",
        "story" to "Автоцентр",
        "detail" to "Подробности",
        "assign" to "Назначение",
    )
private val intents =
    listOf("Обсудить участие", "Передать в управление", "Предложить объект", "Задать вопрос")
private val phases = listOf("Получено", "В работе", "Встреча предложена", "Встреча подтверждена")
private val states = listOf("Новая", "Назначена", "На проверке", "Закрыта", "На доработке")

class Block
internal constructor(
    val kind: String,
    val title: String,
    val sub: String,
    val hint: String,
    internal val tap: ((String) -> Unit)?,
) {
    val clickable: Boolean
        get() = tap != null
}

class Contour(initial: String) {
    internal var db =
        if (initial.isBlank()) Local()
        else codec.decodeFromString<Snapshot>(initial).also { require(it.version == 1) }.content

    init {
        require(
            db.role in roles.indices &&
                db.serviceTickets.all { it.stage in states.indices } &&
                db.contacts.all { it.kind in intents.indices && it.stage in phases.indices }
        )
    }

    private val stack = mutableListOf("home")
    val page: String
        get() = stack.last()

    val canBack: Boolean
        get() = stack.size > 1

    val roleName: String
        get() = roles[db.role]

    internal val role
        get() = db.role

    private val sections
        get() = tabs[role]

    private val nav
        get() = sections.take(3) + "more"

    fun navTitle(i: Int) = names.getValue(nav[i])

    fun navKey(i: Int) = nav[i]

    val selected: Int
        get() = nav.indexOf(stack.getOrNull(1) ?: "home").let { if (it < 0) 3 else it }

    val title: String
        get() =
            if (page == "home")
                listOf(
                    "Обзор портфеля",
                    "Управление",
                    "Диспетчерская",
                    "Мои активы",
                    "Моя аренда",
                    "Проекты Фиденты",
                )[role]
            else names.getValue(page)

    fun snapshot() = codec.encodeToString(Snapshot(1, db))

    private var now = 0L
    private var stamp = ""
    private var ticketId = 0
    private var staff = "Техник смены"
    private var hours = 4
    private var requestKind = 0
    private var linked = false
    private var story = 0
    private var details = Pair("", "")
    internal var period = 2
    internal var filter = 0
    private val blocks = mutableListOf<Block>()

    fun activate(index: Int, input: String, millis: Long, localTime: String) {
        now = millis
        stamp = localTime
        blocks.getOrNull(index)?.tap?.invoke(input.trim().take(600))
    }

    fun navigate(i: Int) {
        root(nav[i])
    }

    fun chooseRole() {
        if (page != "roles") push("roles")
    }

    fun back() {
        if (canBack) stack.removeAt(stack.lastIndex)
    }

    private fun root(key: String) {
        stack.clear()
        stack.add("home")
        if (key != "home") push(key)
    }

    internal fun push(key: String) {
        stack.add(key)
        filter = 0
    }

    internal fun detail(a: String, b: String) {
        details = a to b
        push("detail")
    }

    internal fun row(
        title: String,
        sub: String = "",
        kind: String = "row",
        hint: String = "",
        tap: ((String) -> Unit)? = null,
    ) {
        blocks.add(Block(kind, title, sub, hint, tap))
    }

    internal fun heading(s: String) = row(s, kind = "heading")

    internal fun action(s: String, tap: (String) -> Unit) = row(s, kind = "primary", tap = tap)

    private fun link(k: String, sub: String = "") {
        row(names.getValue(k), sub) { push(k) }
    }

    private fun pick(i: Int) {
        db.role = i
        period = 2
        root("home")
    }

    fun screen(currentMillis: Long): List<Block> {
        now = currentMillis
        blocks.clear()
        when (page) {
            "roles" -> {
                row(
                    "Демо на одном устройстве",
                    "Все роли используют общую историю. Не вводите персональные данные.",
                    "note",
                )
                roles.forEachIndexed { i, r ->
                    row(
                        r,
                        listOf(
                            "Портфель и аналитика",
                            "Объекты и договоры",
                            "Назначение исполнителей",
                            "Доходы и отчёты",
                            "Заявки и счета",
                            "Истории и обращения",
                        )[i],
                        if (i == role) "selected" else "row",
                    ) {
                        pick(i)
                    }
                }
                row("Сбросить демо") { push("reset") }
            }
            "reset" -> {
                row("Будут удалены локальные изменения этой версии.", "", "note")
                action("Удалить изменения") {
                    db = Local()
                    pick(0)
                }
            }
            "home" -> home()
            "more" -> {
                link("roles", roleName)
                sections.drop(1).forEach { link(it) }
                row("Android  /  0.2.0", "Демонстрационные данные · Офлайн", "note")
            }
            "detail" -> row(details.first, details.second)
            "objects" ->
                if (role == 5) {
                    hero()
                    row(
                        "Автомобильный комплекс",
                        "Богатырский проспект · Санкт-Петербург\nРеконструкция, благоустройство и сдача в аренду.",
                    ) {
                        detail(
                            "Паспорт объекта",
                            "Автоцентр на Богатырском проспекте\n\nПрофиль · автосервис\nРаботы · реконструкция помещений и территории\nРезультат · все помещения сданы в 2022 году",
                        )
                    }
                    action("Обсудить похожий проект") { request(1, true) }
                } else portfolio()
            "saved" -> if (db.pinned) hero() else link("objects", "Пока нет сохранённых проектов")
            "story" -> storyPage()
            "leads" -> leads()
            "request" -> {
                row(
                    intents[requestKind],
                    if (linked) "По примеру автоцентра на Богатырском" else "Демо без отправки",
                )
                row("Создать демо-обращение", "", "input", "Комментарий (необязательно)") {
                    db.contacts.add(
                        0,
                        Lead(
                            1 + (db.contacts.maxOfOrNull { l -> l.id } ?: 1000),
                            requestKind,
                            it,
                            linked,
                        ),
                    )
                    root("leads")
                }
            }
            "tickets" -> tickets()
            "ticket" -> ticket()
            "assign" -> assign()
            "chat" -> chat()
            else -> business()
        }
        return blocks.toList()
    }

    private val active
        get() = db.serviceTickets.count { it.stage != 3 }

    private fun home() {
        if (role == 5) {
            hero()
            heading("Что вас интересует?")
            intents.forEachIndexed { i, s ->
                row(
                    s,
                    listOf(
                        "Подобрать проект",
                        "Обсудить свой объект",
                        "Рассмотреть продажу",
                        "Связаться с командой",
                    )[i],
                ) {
                    request(i, false)
                }
            }
            link("saved", if (db.pinned) "1 объект" else "Сохранённые проекты")
            return
        }
        if (role == 0 || role == 3)
            row(money(sums(2).first), "Поступления · май 2026", "chart") { push("finance") }
        else row("$active", "Активные заявки", "metric") { push("tickets") }
        if (role == 4) {
            row("БЦ «Невский Дом» · офис 312", kind = "note")
            action("Новая заявка") { root("tickets") }
        }
        heading("Быстрый доступ")
        listOf(
                "analytics tickets reports",
                "tickets tenants leads",
                "tickets chat team",
                "reports contracts chat",
                "tickets bills chat",
            )[role]
            .split(" ")
            .forEach {
                link(
                    it,
                    when (it) {
                        "tickets" -> "Активных заявок · $active"
                        "analytics" -> "Загрузка площадей и динамика"
                        "reports" -> "Финансы и эксплуатация"
                        "leads" -> "Запросы из приложения"
                        "chat" -> "Переписка по объекту"
                        "bills" -> "Начисления за аренду"
                        "contracts" -> "Сроки и условия"
                        "team" -> "Исполнители и контакты"
                        else -> "Компании и помещения"
                    },
                )
            }
    }

    private fun request(k: Int, obj: Boolean) {
        requestKind = k
        linked = obj
        push("request")
    }

    private fun hero() {
        row("Автоцентр на Богатырском", "ИСТОРИЯ ОБЪЕКТА  /  01—03", "photo0") {
            story = 0
            push("story")
        }
        row(if (db.pinned) "Убрать из избранного" else "Сохранить в избранное", kind = "link") {
            db.pinned = !db.pinned
        }
    }

    fun swipe(forward: Boolean) {
        if (page == "story") story = (story + if (forward) 1 else -1).coerceIn(0, 2)
    }

    private fun storyPage() {
        row(
            listOf("Богатырский проспект", "Реконструкция", "2022")[story],
            "0${story+1}   /   03",
            "photo$story",
        )
        row(
            listOf(
                "Зданию и территории требовался капитальный ремонт.",
                "Команда обновила помещения и благоустроила территорию.",
                "Все помещения комплекса сданы в аренду.",
            )[story],
            kind = "note",
        )
        if (story < 2) action("Далее  →") { swipe(true) }
        else action("Обсудить похожий проект") { request(1, true) }
        if (story > 0) row("Предыдущий кадр", kind = "link") { swipe(false) }
    }

    private fun leads() {
        if (db.contacts.isEmpty())
            row("Нет обращений", "Первое обращение можно создать в роли гостя.")
        db.contacts.forEach { l ->
            row(
                "№ ${l.id} · ${phases[l.stage]}",
                listOfNotNull(
                        intents[l.kind],
                        if (l.linked) "Автоцентр на Богатырском" else null,
                        l.note.ifEmpty { null },
                        if (l.stage >= 2) "Видеовстреча · 15:00 МСК (демо)" else null,
                    )
                    .joinToString("\n"),
            )
            if ((l.stage < 2 && role == 1) || (l.stage == 2 && role == 5))
                action(
                    listOf("Взять в работу", "Предложить встречу", "Подтвердить встречу")[l.stage]
                ) {
                    l.stage++
                }
        }
        if (role == 5) action("Новое обращение") { root("home") }
    }

    private fun tickets() {
        if (role == 4)
            row("Создать заявку", "", "input", "Что случилось в офисе 312?") {
                if (it.isNotBlank()) {
                    val t =
                        Ticket(
                            (db.serviceTickets.maxOfOrNull { t -> t.id } ?: 311) + 1,
                            it.take(100),
                            events = mutableListOf("$stamp · Арендатор · Заявка создана"),
                        )
                    db.serviceTickets.add(0, t)
                    ticketId = t.id
                    push("ticket")
                }
            }
        row(
            "В работе · $active",
            "Просрочено · ${db.serviceTickets.count{late(it)}}     Закрыто · ${db.serviceTickets.size-active}",
        )
        if (role == 0) {
            states.forEachIndexed { i, s ->
                row(s, db.serviceTickets.count { it.stage == i }.toString())
            }
            return
        }
        db.serviceTickets
            .sortedBy { it.stage == 3 }
            .forEach { t ->
                row(
                    t.title,
                    "№ ${t.id} · ${states[t.stage]}" +
                        (if (t.high) " · Срочно" else "") +
                        (if (late(t)) " · Срок истёк" else ""),
                ) {
                    ticketId = t.id
                    push("ticket")
                }
            }
    }

    private fun late(t: Ticket) = t.stage == 1 && now > (t.due ?: Long.MAX_VALUE)

    private fun current() = db.serviceTickets.first { it.id == ticketId }

    private fun commit(t: Ticket, n: Int, event: String) {
        t.stage = n
        t.events.add("$stamp · $roleName\n$event")
    }

    private fun ticket() {
        val t = current()
        row(
            "№ ${t.id} · ${states[t.stage]}",
            t.title +
                "\nОфис 312" +
                (t.worker?.let { " · $it" } ?: "") +
                if (t.stage == 1 && t.due != null)
                    (if (late(t)) "\nСрок истёк" else "\nОсталось минут · ${(t.due!!-now)/60000}")
                else "",
        )
        if (role == 1 || role == 2) {
            if (t.stage in listOf(0, 4) || (t.stage == 1 && role == 1))
                action(if (t.stage == 1) "Переназначить" else "Назначить исполнителя") {
                    staff = t.worker?.takeIf { it == "Дежурный инженер" } ?: "Техник смены"
                    hours = 4
                    push("assign")
                }
            if (t.stage == 1) action("Работа выполнена") { commit(t, 2, "Ожидается подтверждение") }
            if (role == 1 && t.stage != 3) {
                row(
                    if (t.high) "Снизить приоритет" else "Повысить приоритет",
                    "",
                    "input",
                    "Причина изменения",
                ) {
                    if (it.isNotBlank()) {
                        t.high = !t.high
                        commit(
                            t,
                            t.stage,
                            (if (t.high) "Срочно" else "Обычный приоритет") + " · $it",
                        )
                    }
                }
                if (t.stage == 2)
                    row("Закрыть от имени УК", "", "input", "Причина закрытия") {
                        if (it.isNotBlank()) commit(t, 3, it)
                    }
            }
        }
        if (role == 4 && t.stage == 2) {
            action("Подтвердить и закрыть") { commit(t, 3, "Работа принята") }
            row("Вернуть на доработку", "", "input", "Что осталось исправить?") {
                if (it.isNotBlank()) commit(t, 4, it)
            }
        }
        heading("История заявки")
        t.events.reversed().forEach { row(it, kind = "note") }
    }

    private fun assign() {
        val t = current()
        listOf("Техник смены", "Дежурный инженер").forEach { s ->
            row(s, kind = if (staff == s) "selected" else "row") { staff = s }
        }
        heading("Срок выполнения")
        options(listOf("1 час", "4 часа", "8 часов"), listOf(1, 4, 8).indexOf(hours)) {
            hours = listOf(1, 4, 8)[it]
        }
        val again = t.stage == 1
        row(
            "Назначить",
            kind = if (again) "input" else "primary",
            hint = "Причина переназначения",
        ) {
            if (!again || it.isNotBlank()) {
                t.worker = staff
                t.due = now + hours * 3600000L
                commit(t, 1, "$staff · $hours ч $it")
                back()
            }
        }
    }

    private fun chat() {
        if (role in 1..2)
            options(listOf("Арендатор", "Собственник"), if (db.tOwnerChat) 1 else 0) {
                db.tOwnerChat = it == 1
            }
        val messages =
            if (role == 3 || role in 1..2 && db.tOwnerChat) db.ownerThread else db.tenantThread
        messages.forEach { m ->
            row(
                m.text,
                roles.getOrNull(m.who).orEmpty() + "  " + m.time.orEmpty(),
                if (m.who == role) "selected" else "row",
            )
        }
        row("Отправить в демо", "", "input", "Сообщение") {
            if (it.isNotBlank()) messages.add(Message(role, it, stamp))
        }
    }

    internal fun options(labels: List<String>, selected: Int, choose: (Int) -> Unit) {
        labels.forEachIndexed { i, s ->
            row(s, kind = if (i == selected) "on" else "off") { choose(i) }
        }
    }
}
