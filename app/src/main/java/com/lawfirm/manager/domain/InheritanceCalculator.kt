package com.lawfirm.manager.domain

import com.lawfirm.manager.domain.Frac.Companion.ONE
import com.lawfirm.manager.domain.Frac.Companion.ZERO
import com.lawfirm.manager.domain.Frac.Companion.of

enum class Heir(val ar: String, val max: Int) {
    HUSBAND("الزوج", 1), WIFE("الزوجة", 4),
    FATHER("الأب", 1), MOTHER("الأم", 1), GRANDFATHER("الجد (أبو الأب)", 1),
    GRANDMOTHER_MAT("الجدة (أم الأم)", 1), GRANDMOTHER_PAT("الجدة (أم الأب)", 1),
    SON("الابن", 20), DAUGHTER("البنت", 20),
    GRANDSON("ابن الابن", 20), GRANDDAUGHTER("بنت الابن", 20),
    FULL_BROTHER("الأخ الشقيق", 20), FULL_SISTER("الأخت الشقيقة", 20),
    PAT_BROTHER("الأخ لأب", 20), PAT_SISTER("الأخت لأب", 20),
    MAT_BROTHER("الأخ لأم", 20), MAT_SISTER("الأخت لأم", 20)
}

data class HeirShare(val heir: Heir, val count: Int, val share: Frac, val basis: String, val blockedReason: String?)
data class InheritanceResult(val shares: List<HeirShare>, val notes: List<String>, val error: String? = null)

/**
 * Inheritance engine (Hanafi-based, close to Egyptian Law 77/1943):
 * fixed shares (فروض), residuary (تعصيب), exclusion (حجب), proportional reduction (عول), return (رد).
 * Grandfather excludes siblings (Hanafi). Distant relatives (ذوو الأرحام / العصبة البعيدة) are not modeled.
 * For guidance only – must be reviewed by a specialist before use in a case.
 */
object InheritanceCalculator {

    fun calculate(counts: Map<Heir, Int>): InheritanceResult {
        fun c(h: Heir) = counts[h] ?: 0
        if (counts.values.sum() == 0) return InheritanceResult(emptyList(), emptyList(), "اختر وارثاً واحداً على الأقل")
        if (c(Heir.HUSBAND) > 0 && c(Heir.WIFE) > 0) return InheritanceResult(emptyList(), emptyList(), "لا يجتمع زوج وزوجة في تركة واحدة")

        val notes = mutableListOf<String>()
        val blocked = linkedMapOf<Heir, String>()
        val basis = mutableMapOf<Heir, MutableList<String>>()

        val son = c(Heir.SON); val dau = c(Heir.DAUGHTER)
        val hasFather = c(Heir.FATHER) > 0
        val hasGf = c(Heir.GRANDFATHER) > 0 && !hasFather
        if (c(Heir.GRANDFATHER) > 0 && hasFather) blocked[Heir.GRANDFATHER] = "محجوب بالأب"
        val hasMother = c(Heir.MOTHER) > 0

        val gsE = if (son > 0) 0 else c(Heir.GRANDSON)
        if (son > 0 && c(Heir.GRANDSON) > 0) blocked[Heir.GRANDSON] = "محجوب بالابن"
        val gdBySon = son > 0
        val gdByDaughters = !gdBySon && dau >= 2 && gsE == 0
        val gdE = if (gdBySon || gdByDaughters) 0 else c(Heir.GRANDDAUGHTER)
        if (c(Heir.GRANDDAUGHTER) > 0 && gdE == 0)
            blocked[Heir.GRANDDAUGHTER] = if (gdBySon) "محجوبة بالابن" else "محجوبة لاستكمال البنات الثلثين"

        val hasDesc = son > 0 || dau > 0 || c(Heir.GRANDSON) > 0 || c(Heir.GRANDDAUGHTER) > 0
        val hasMaleDesc = son > 0 || gsE > 0
        val asc = when { hasFather -> Heir.FATHER; hasGf -> Heir.GRANDFATHER; else -> null }

        // Siblings
        val fullBlocked = hasMaleDesc || asc != null
        val fb = if (fullBlocked) 0 else c(Heir.FULL_BROTHER)
        val fs = if (fullBlocked) 0 else c(Heir.FULL_SISTER)
        val why = "محجوب بالفرع الوارث المذكر أو بالأب/الجد"
        if (fullBlocked) {
            if (c(Heir.FULL_BROTHER) > 0) blocked[Heir.FULL_BROTHER] = why
            if (c(Heir.FULL_SISTER) > 0) blocked[Heir.FULL_SISTER] = why
        }
        val daughtersLine = dau > 0 || gdE > 0
        val fsAsabaGhayr = fs > 0 && fb == 0 && daughtersLine
        val patBlockedBase = fullBlocked || fb > 0 || fsAsabaGhayr
        val pb = if (patBlockedBase) 0 else c(Heir.PAT_BROTHER)
        val psBlocked = patBlockedBase || (fs >= 2 && pb == 0)
        val ps = if (psBlocked) 0 else c(Heir.PAT_SISTER)
        val whyPat = "محجوب بالأقرب منه (فرع وارث/أب/جد/أخ شقيق/أخوات شقيقات)"
        if (c(Heir.PAT_BROTHER) > 0 && pb == 0) blocked[Heir.PAT_BROTHER] = whyPat
        if (c(Heir.PAT_SISTER) > 0 && ps == 0) blocked[Heir.PAT_SISTER] = whyPat
        val matBlocked = hasDesc || asc != null
        val mm = if (matBlocked) 0 else c(Heir.MAT_BROTHER)
        val mf = if (matBlocked) 0 else c(Heir.MAT_SISTER)
        if (matBlocked) {
            if (c(Heir.MAT_BROTHER) > 0) blocked[Heir.MAT_BROTHER] = "محجوب بالفرع الوارث أو الأب/الجد"
            if (c(Heir.MAT_SISTER) > 0) blocked[Heir.MAT_SISTER] = "محجوبة بالفرع الوارث أو الأب/الجد"
        }

        // Grandmothers
        val gmMat = if (c(Heir.GRANDMOTHER_MAT) > 0 && !hasMother) 1 else 0
        val gmPat = if (c(Heir.GRANDMOTHER_PAT) > 0 && !hasMother && !hasFather) 1 else 0
        if (c(Heir.GRANDMOTHER_MAT) > 0 && gmMat == 0) blocked[Heir.GRANDMOTHER_MAT] = "محجوبة بالأم"
        if (c(Heir.GRANDMOTHER_PAT) > 0 && gmPat == 0) blocked[Heir.GRANDMOTHER_PAT] = "محجوبة بالأم أو الأب"

        // ---- Fixed shares ----
        val fixed = linkedMapOf<Heir, Frac>()
        if (c(Heir.HUSBAND) > 0) fixed[Heir.HUSBAND] = if (hasDesc) of(1, 4) else of(1, 2)
        if (c(Heir.WIFE) > 0) fixed[Heir.WIFE] = if (hasDesc) of(1, 8) else of(1, 4)
        val spouse = fixed[Heir.HUSBAND] ?: fixed[Heir.WIFE] ?: ZERO

        if (hasMother) {
            val sibTotal = listOf(Heir.FULL_BROTHER, Heir.FULL_SISTER, Heir.PAT_BROTHER, Heir.PAT_SISTER, Heir.MAT_BROTHER, Heir.MAT_SISTER).sumOf { c(it) }
            fixed[Heir.MOTHER] = when {
                hasDesc || sibTotal >= 2 -> of(1, 6)
                hasFather && !spouse.isZero -> {
                    notes += "مسألة العمريتين: للأم ثلث الباقي بعد فرض أحد الزوجين"
                    (ONE - spouse) / 3
                }
                else -> of(1, 3)
            }
        }
        if (asc != null && hasDesc) fixed[asc] = of(1, 6)
        val gmCount = gmMat + gmPat
        if (gmCount > 0) {
            if (gmMat == 1) fixed[Heir.GRANDMOTHER_MAT] = of(1, 6) / gmCount
            if (gmPat == 1) fixed[Heir.GRANDMOTHER_PAT] = of(1, 6) / gmCount
        }
        if (son == 0) {
            if (dau == 1) fixed[Heir.DAUGHTER] = of(1, 2) else if (dau >= 2) fixed[Heir.DAUGHTER] = of(2, 3)
            if (gsE == 0 && gdE > 0) {
                fixed[Heir.GRANDDAUGHTER] = when (dau) {
                    0 -> if (gdE == 1) of(1, 2) else of(2, 3)
                    else -> of(1, 6) // exactly one daughter: completing two thirds
                }
            }
        }
        if (fs > 0 && fb == 0 && !daughtersLine) fixed[Heir.FULL_SISTER] = if (fs == 1) of(1, 2) else of(2, 3)
        val psAsabaGhayr = ps > 0 && pb == 0 && fs == 0 && fb == 0 && daughtersLine
        if (ps > 0 && pb == 0 && !psAsabaGhayr) {
            if (fs == 0 && fb == 0) fixed[Heir.PAT_SISTER] = if (ps == 1) of(1, 2) else of(2, 3)
            else if (fs == 1 && fb == 0) fixed[Heir.PAT_SISTER] = of(1, 6)
        }
        val mat = mm + mf
        if (mat > 0) {
            val total = if (mat == 1) of(1, 6) else of(1, 3)
            if (mm > 0) fixed[Heir.MAT_BROTHER] = total * mm / mat
            if (mf > 0) fixed[Heir.MAT_SISTER] = total * mf / mat
        }

        // ---- Residuary (تعصيب) in priority order ----
        val asaba = mutableListOf<Pair<Heir, Int>>()
        when {
            son > 0 -> { asaba += Heir.SON to 2 * son; if (dau > 0) asaba += Heir.DAUGHTER to dau }
            gsE > 0 -> { asaba += Heir.GRANDSON to 2 * gsE; if (gdE > 0) asaba += Heir.GRANDDAUGHTER to gdE }
            asc != null -> asaba += asc to 1
            fb > 0 -> { asaba += Heir.FULL_BROTHER to 2 * fb; if (fs > 0) asaba += Heir.FULL_SISTER to fs }
            fsAsabaGhayr -> asaba += Heir.FULL_SISTER to fs
            pb > 0 -> { asaba += Heir.PAT_BROTHER to 2 * pb; if (ps > 0) asaba += Heir.PAT_SISTER to ps }
            psAsabaGhayr -> asaba += Heir.PAT_SISTER to ps
        }

        val result = linkedMapOf<Heir, Frac>()
        fun tag(h: Heir, t: String) { basis.getOrPut(h) { mutableListOf() }.add(t) }
        fixed.forEach { (h, f) -> result[h] = f; tag(h, "فرض") }
        val total = fixed.values.fold(ZERO) { a, b -> a + b }

        when {
            total > ONE -> {
                notes += "عالت المسألة: مجموع الفروض $total فتُخفَّض الأنصبة بنسبة العول"
                fixed.forEach { (h, f) -> result[h] = f / total; tag(h, "عول") }
            }
            total < ONE -> {
                val rem = ONE - total
                if (asaba.isNotEmpty()) {
                    val w = asaba.sumOf { it.second }
                    asaba.forEach { (h, wt) -> result[h] = (result[h] ?: ZERO) + rem * wt / w; tag(h, "تعصيب") }
                } else {
                    val eligible = fixed.keys.filter { it != Heir.HUSBAND && it != Heir.WIFE }
                    val pool = eligible.ifEmpty { fixed.keys.toList() }
                    if (pool.isNotEmpty()) {
                        val s = pool.fold(ZERO) { a, h -> a + fixed.getValue(h) }
                        pool.forEach { h -> result[h] = fixed.getValue(h) + rem * fixed.getValue(h) / s; tag(h, "رد") }
                        notes += if (eligible.isEmpty()) "رد الباقي على أحد الزوجين لعدم وجود وارث آخر"
                        else "ردّ الباقي على أصحاب الفروض (عدا الزوجين) بنسبة فروضهم"
                    } else notes += "لا يوجد وارث: يؤول الباقي لبيت المال"
                }
            }
        }

        val list = Heir.values().filter { c(it) > 0 }.map { h ->
            val sh = result[h] ?: ZERO
            val reason = if (!sh.isZero) null else blocked[h]
                ?: if (asaba.any { it.first == h }) "عاصب لم يبقَ له شيء بعد الفروض" else "لا نصيب له"
            HeirShare(h, c(h), sh, basis[h]?.joinToString(" + ") ?: "—", reason)
        }
        return InheritanceResult(list, notes)
    }
}
