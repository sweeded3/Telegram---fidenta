package ru.fidenta.contour
import kotlin.js.Date
private val w: dynamic = js("window")
private val d: dynamic = w.document
private val storeKey = "fidenta_demo_telegram_05"
private fun restore():Contour = try { Contour(w.localStorage.getItem(storeKey) as String? ?: "") } catch(e:Throwable){Contour("")}
private val app=restore()
private fun esc(s:String)=s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;")
private fun node(id:String):dynamic=d.getElementById(id)
private val tg:dynamic = js("window.Telegram && window.Telegram.WebApp && window.Telegram.WebApp.initData ? window.Telegram.WebApp : null")
private fun goBack(){app.back();render()}
private fun render(){
    val main=node("main")
    val rows=app.screen(Date.now().toLong()).toMutableList()
    fun extra(title:String,sub:String,action:()->Unit){
        rows.add(Block("row",title,sub,""){action()})
    }
    if(app.page=="more" || app.page=="home"){
        if(app.role==5) rows.add(Block("heading","Новости","","",null))
        if(app.role==5) extra("Автоцентр на Богатырском","Из архива проектов · Санкт-Петербург"){app.detail("Автоцентр на Богатырском","Команда реконструировала помещения и благоустроила территорию. Все помещения были сданы в 2022 году.")}
    }
    node("alerts").onclick={_:dynamic->
        when(app.role){
            0,3 -> {app.period=2;app.push("reports")}
            1,2,4 -> app.push("tickets")
            else -> app.push("leads")
        }
        render()
    }
    node("notice").textContent=when(app.role){
        0,3 -> "Готов отчёт за май · Открыть сводку"
        1,2,4 -> "Активные заявки · "+app.db.serviceTickets.count{it.stage!=3}
        else -> "Мои обращения · "+app.db.contacts.size
    }
    node("alerts").hidden=app.page!="home"
    val nav=node("nav")
    node("role").textContent=app.roleName+" ﹀"
    node("title").textContent=app.title
    node("back").hidden=!app.canBack
    if(tg!=null){ if(app.canBack) tg.BackButton.show() else tg.BackButton.hide() }
    nav.innerHTML=(0..3).joinToString(""){i->
        """<button id="nav$i" class="${if(i==app.selected)"active" else ""}"><svg><use href="#${app.navKey(i)}"/></svg>${app.navTitle(i)}</button>"""
    }
    for(i in 0..3)node("nav$i").onclick={_:dynamic->app.navigate(i);render()}
    main.innerHTML=rows.mapIndexed{i,b->
        val title=esc(if(b.title=="Android  /  0.2.0") "Telegram · 0.5" else b.title)
        val sub=if(b.sub.isEmpty()) "" else "<small>"+esc(b.sub)+"</small>"
        val graph=if(b.kind=="chart") {
            val values=(0..2).map{app.sums(it).first}
            "<div class='trend'>"+listOf("Мар","Апр","Май").mapIndexed{n,label->
                "<div><b style='height:"+values[n]*48/values.max()+"px'></b>"+label+"</div>"
            }.joinToString("")+"</div>"
        }else ""
        val tag=if(b.clickable)"button" else "div"
        when(b.kind){
            "heading"->"<h2>$title</h2>"
            "input"->"""<div class="field"><textarea id="t$i" maxlength="600" placeholder="${esc(b.hint)}" aria-label="${esc(b.hint)}"></textarea><button class="primary" id="r$i">$title</button></div>"""
            else -> """<$tag class="block ${b.kind}" id="r$i"><span><strong>$title</strong>$sub</span>$graph${if(b.clickable && b.kind in listOf("row","chart","metric","photo0"))"<i>›</i>" else ""}</$tag>"""
        }
    }.joinToString("")
    rows.forEachIndexed{i,b->if(b.clickable)node("r$i").onclick={_:dynamic->
        val field=node("t$i")
        val value=if(field==null) "" else field.value as String
        if(field!=null && value.isBlank() && app.page!="request"){
            field.focus();field.setCustomValidity("Заполните поле");field.reportValidity();field.setCustomValidity("")
        }else{
            val before=app.page
            val offset=w.scrollY
            app.activate(i,value,Date.now().toLong(),js("new Date().toLocaleString('ru-RU',{day:'2-digit',month:'2-digit',hour:'2-digit',minute:'2-digit'})") as String)
            render()
            if(before==app.page) w.scrollTo(0,offset)
        }
    }}
    try{w.localStorage.setItem(storeKey,app.snapshot())}catch(e:Throwable){node("mode").textContent="Демо · до перезагрузки"}
    w.scrollTo(0,0)
}
fun main(){
    node("role").onclick={_:dynamic->app.chooseRole();render()}
    node("back").onclick={_:dynamic->goBack()}
    if(tg!=null){tg.ready();tg.expand();tg.BackButton.onClick{goBack()}}
    var x=0.0
    var y=0.0
    node("main").ontouchstart={e:dynamic->x=e.touches[0].clientX;y=e.touches[0].clientY}
    node("main").ontouchend={e:dynamic->
        val delta=(e.changedTouches[0].clientX as Double)-x
        if(app.page=="story" && kotlin.math.abs(delta)>kotlin.math.max(55.0,kotlin.math.abs((e.changedTouches[0].clientY as Double)-y))){app.swipe(delta<0);render()}
    }
    render()
}
