package com.example.core

fun localized(lang: AppLanguage, en: String, gu: String, hi: String = en): String =
    when (lang) {
        AppLanguage.EN -> en
        AppLanguage.GU -> gu
        AppLanguage.HI -> hi
    }

object AppCopy {
    fun appTitle(lang: AppLanguage) = localized(
        lang,
        en = "Gujarat Police Academy",
        gu = "ગુજરાત પોલીસ એકેડેમી",
        hi = "गुजरात पुलिस अकादमी"
    )

    fun tagline(lang: AppLanguage) = localized(
        lang,
        en = "Train Smart. Prepare Strong. Serve the Nation.",
        gu = "સ્માર્ટ તાલીમ. મજબૂત તૈયારી. રાષ્ટ્ર સેવા.",
        hi = "स्मार्ट प्रशिक्षण। मजबूत तैयारी। राष्ट्र सेवा।"
    )

    fun disclaimer(lang: AppLanguage) = localized(
        lang,
        en = "Independent exam preparation platform. Not affiliated with or endorsed by Gujarat Police, Government of Gujarat, or Emergency 112.",
        gu = "સ્વતંત્ર પરીક્ષા તૈયારી પ્લેટફોર્મ. ગુજરાત પોલીસ, ગુજરાત સરકાર કે ઇમરજન્સી ૧૧૨ સાથે સંકળાયેલ નથી.",
        hi = "स्वतंत्र परीक्षा तैयारी मंच। गुजरात पुलिस, गुजरात सरकार या आपातकालीन 112 से संबद्ध नहीं है।"
    )

    fun navHome(lang: AppLanguage) = localized(lang, "Dashboard", "ડેશબોર્ડ", "डैशबोर्ड")
    fun navTests(lang: AppLanguage) = localized(lang, "Tests", "પરીક્ષા", "परीक्षा")
    fun navAi(lang: AppLanguage) = localized(lang, "AI Solver", "AI સોલ્વર", "AI सॉल्वर")
    fun navFitness(lang: AppLanguage) = localized(lang, "Fitness", "ફિટનેસ", "फिटनेस")
    fun navMore(lang: AppLanguage) = localized(lang, "Hub", "હબ", "हब")
}
