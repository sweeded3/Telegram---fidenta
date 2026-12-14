package ru.fidenta.contour

private data class Lease(
    val site: String,
    val company: String,
    val agreement: String,
    val term: String,
    val area: Int,
    val unit: String,
)

private val leases =
    listOf(
        Lease(
            "БЦ «Невский Дом»",
            "ООО «ТехноПлюс»",
            "ФД-2024-047",
            "01.03.24 — 28.02.27",
            185,
            "Офис 312",
        ),
        Lease(
            "ТЦ «Галерея»",
            "ООО «Гастроном»",
            "ФД-2023-018",
            "01.06.23 — 31.05.26",
            420,
            "Секция А-14",
        ),
        Lease(
            "Склад на Энергетиков",
            "АО «СевероТранс»",
            "ФД-2025-062",
            "01.07.25 — 30.06.27",
            5400,
            "Складской блок",
        ),
        Lease(
            "Автосалон «Север»",
            "ООО «АвтоСтиль»",
            "ФД-2022-009",
            "01.01.22 — 31.12.24",
            1800,
            "Автосалон",
        ),
    )
private val team =
    listOf(
        "Михаил Иванов",
        "Дмитрий Козлов",
        "Елена Смирнова",
        "Сергей Петров",
        "Алина Соколова",
        "Наталья Волкова",
        "Андрей Новиков",
    )
private val jobs =
    listOf("Техник", "Инженер", "Управляющий", "Диспетчер", "Бухгалтер", "Юрист", "Директор")
private val months = listOf("Март", "Апрель", "Май")

internal fun money(v: Int) = v.toString().reversed().chunked(3).joinToString(" ").reversed() + " ₽"

internal fun Contour.sums(i: Int) =
    if (role == 3) listOf(590000 to 124500, 615000 to 130000, 630000 to 132000)[i]
    else listOf(1637000 to 405000, 1700000 to 421500, 1842000 to 412600)[i]

private fun Contour.count() =
    when (role) {
        4 -> 1
        3 -> 3
        else -> 4
    }

internal fun Contour.portfolio() {
    leases.take(count()).forEach { l ->
        row(l.site, "${l.unit}  ·  ${l.area} м²") {
            detail(
                l.site,
                "${l.unit} · ${l.area} м²\n\n${l.company}\nДоговор ${l.agreement}\n${l.term}",
            )
        }
    }
}

internal fun Contour.business() {
    row("Демонстрационные данные · май 2026", kind = "note")
    when (page) {
        "team" -> {
            options(
                if (role == 2) listOf("Все", "До 3 заявок")
                else listOf("Все", "На объектах", "В офисе"),
                filter,
            ) {
                filter = it
            }
            team.take(if (role == 2) 2 else 7).forEachIndexed { i, n ->
                val jobsCount = listOf(5, 3, 8, 15, 0, 2, 0)[i]
                if (
                    filter == 0 ||
                        filter == 1 && (if (role == 2) jobsCount <= 3 else i < 4) ||
                        filter == 2 && i >= 4
                ) {
                    val site =
                        listOf(leases[1].site, leases[2].site, leases[0].site, "Диспетчерская")
                            .getOrElse(i) { "Главный офис" }
                    row(n, jobs[i] + " · " + site) {
                        detail(n, "${jobs[i]}\n$site\nЗаявок в работе · $jobsCount")
                    }
                }
            }
        }
        "contracts",
        "tenants" -> {
            val tenants = page == "tenants"
            if (role != 4)
                options(listOf("Все", if (tenants) "С долгом" else "Истекают"), filter) {
                    filter = it
                }
            leases.take(count()).forEachIndexed { i, l ->
                if (filter == 0 || i == (if (tenants) 3 else 1)) {
                    val status = listOf("Действует", "Истекает", "Действует", "Завершён")[i]
                    val debt = if (i == 3) "94 300 ₽" else "Нет"
                    row(
                        if (tenants) l.company else l.agreement,
                        if (tenants) l.site else l.company + " · " + status,
                    ) {
                        detail(
                            l.company,
                            "${l.site}\n${l.unit} · ${l.area} м²\n\n${l.agreement}\n${l.term}\n$status" +
                                if (tenants) "\nДолг · $debt\nЗаявки · ${listOf(2,1,3,0)[i]}"
                                else "",
                        )
                    }
                }
            }
        }
        "bills" -> {
            options(listOf("Все", "К оплате", "Оплачено"), filter) { filter = it }
            if (filter != 2) row("185 400 ₽", "К оплате до 15 мая", "metric")
            listOf("Май", "Апрель", "Март", "Февраль", "Январь").forEachIndexed { i, m ->
                if (filter == 0 || (filter == 1) == (i == 0)) {
                    val fee = listOf(28400, 26200, 26200, 24800, 24800)[i]
                    val total = money(157000 + fee)
                    row("$m 2026", total + if (i == 0) " · К оплате" else " · Оплачено") {
                        detail(
                            "$m 2026",
                            "Аренда · 142 000 ₽\nКоммунальные услуги · ${money(fee)}\nОхрана · 9 500 ₽\nУборка · 5 500 ₽\n\nИтого · $total",
                        )
                    }
                }
            }
            row("Оплата отключена", kind = "note")
        }
        else -> {
            options(months, period) { period = it }
            val p = period
            val (gross, cost) = sums(p)
            val net = money(gross - cost)
            val total = if (role == 3) p + 8 else listOf(51, 54, 60)[p]
            val done = if (role == 3) p + 6 else listOf(41, 48, 53)[p]
            val report = "Поступило · $total\nЗакрыто · $done\nВ работе · ${total-done}"
            if (page == "analytics") {
                row(listOf("93,1 %", "94,8 %", "96,2 %")[p], "Заполняемость портфеля", "metric")
                val occ =
                    listOf(
                        listOf(97, 83, 78, 95),
                        listOf(99, 86, 80, 97),
                        listOf(100, 88, 82, 100),
                    )[p]
                leases.forEachIndexed { i, l -> row(l.site, "${occ[i]} %", "bar") }
                row("Эффективность службы", "Закрыто $done из $total") {
                    detail(
                        months[p],
                        report +
                            "\nСредний срок · ${listOf("5,4","5","4,2")[p]} ч\nОценка · ${listOf("8,1","8,4","8,7")[p]} из 10",
                    )
                }
                return
            }
            row(net, "После расходов · ${months[p]}", "metric")
            row("Финансовый отчёт", "Поступления · ${money(gross)}\nРасходы · ${money(cost)}") {
                detail(
                    months[p],
                    "Поступления · ${money(gross)}\nРасходы · ${money(cost)}\nОстаток · $net",
                )
            }
            if (page == "reports")
                row("Эксплуатация", "Заявки за месяц") { detail(months[p], report) }
            row("Структура расходов", money(cost)) {
                val a = cost * 43 / 100
                val b = cost * 24 / 100
                val c = cost * 23 / 100
                detail(
                    "Расходы",
                    "Обслуживание · ${money(a)}\nУборка · ${money(b)}\nОхрана · ${money(c)}\nПрочие · ${money(cost-a-b-c)}",
                )
            }
            heading("Поступления")
            (if (role == 3) listOf(45, 32, 23) else listOf(39, 31, 18, 12)).forEachIndexed { i, pct
                ->
                val sum = money(gross * pct / 100)
                row(leases[i].site, sum) {
                    detail(leases[i].site, "${months[p]} 2026\n$sum · $pct % поступлений")
                }
            }
        }
    }
}
