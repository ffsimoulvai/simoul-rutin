package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RoutineCategory(val labelBn: String) {
    STUDY("পড়াশোনা"),
    HEALTH("স্বাস্থ্য"),
    PRAYER("নামাজ"),
    WORK("কাজ"),
    OTHER("অন্যান্য");

    companion object {
        fun fromRaw(raw: String): RoutineCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class QuizCategory(val labelBn: String) {
    ALL("সব বিষয়"),
    BANGLADESH("বাংলাদেশ"),
    SCIENCE("বিজ্ঞান"),
    TECH("প্রযুক্তি"),
    GENERAL("সাধারণ জ্ঞান");

    companion object {
        fun fromRaw(raw: String): QuizCategory =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

@Keep
@IgnoreExtraProperties
data class RoutineItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val hour: Long = 7L,
    val minute: Long = 0L,
    val enabled: Boolean = true,
    val category: String = RoutineCategory.OTHER.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun categoryEnum(): RoutineCategory = RoutineCategory.fromRaw(category)

    fun formattedTime12h(): String {
        val h24 = hour.toInt().coerceIn(0, 23)
        val m = minute.toInt().coerceIn(0, 59)
        val period = if (h24 >= 12) "PM" else "AM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return "%02d:%02d %s".format(h12, m, period)
    }

    fun timeSortKey(): Int = (hour.toInt() * 60) + minute.toInt()
}

@Keep
@IgnoreExtraProperties
data class QuizResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = QuizCategory.ALL.name,
    val score: Long = 0L,
    val totalQuestions: Long = 0L,
    val bestStreak: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun categoryEnum(): QuizCategory = QuizCategory.fromRaw(category)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class QuizQuestion(
    val id: String,
    val category: QuizCategory,
    val questionBn: String,
    val optionsBn: List<String>,
    val correctIndex: Int,
    val explanationBn: String,
)

object QuizBank {
    val allQuestions: List<QuizQuestion> = listOf(
        QuizQuestion(
            id = "bd_1",
            category = QuizCategory.BANGLADESH,
            questionBn = "বাংলাদেশের জাতীয় সংগীত ‘আমার সোনার বাংলা’ কে রচনা করেছেন?",
            optionsBn = listOf("কাজী নজরুল ইসলাম", "রবীন্দ্রনাথ ঠাকুর", "জসীমউদ্দীন", "জীবনানন্দ দাশ"),
            correctIndex = 1,
            explanationBn = "রবীন্দ্রনাথ ঠাকুর ১৯০৫ সালে ‘আমার সোনার বাংলা’ রচনা করেন।"
        ),
        QuizQuestion(
            id = "bd_2",
            category = QuizCategory.BANGLADESH,
            questionBn = "আন্তর্জাতিক মাতৃভাষা দিবস প্রতি বছর কোন তারিখে পালিত হয়?",
            optionsBn = listOf("১৬ ডিসেম্বর", "২৬ মার্চ", "২১ ফেব্রুয়ারি", "১৪ এপ্রিল"),
            correctIndex = 2,
            explanationBn = "১৯৫২ সালের ২১ ফেব্রুয়ারির ভাষা আন্দোলনের স্মরণে ইউনেস্কো দিনটিকে আন্তর্জাতিক মাতৃভাষা দিবস ঘোষণা করে।"
        ),
        QuizQuestion(
            id = "bd_3",
            category = QuizCategory.BANGLADESH,
            questionBn = "সুন্দরবন বিশ্বের বৃহত্তম কোন ধরনের বনভূমি?",
            optionsBn = listOf("বৃষ্টিবন", "ম্যানগ্রোভ বন", "পাইন বন", "সাভানা বন"),
            correctIndex = 1,
            explanationBn = "সুন্দরবন বিশ্বের বৃহত্তম অখণ্ড ম্যানগ্রোভ বা শ্বাসমূলীয় বন।"
        ),
        QuizQuestion(
            id = "bd_4",
            category = QuizCategory.BANGLADESH,
            questionBn = "পদ্মা সেতুর মূল দৈর্ঘ্য প্রায় কত কিলোমিটার?",
            optionsBn = listOf("৪.৮০ কিমি", "৬.১৫ কিমি", "৭.৫০ কিমি", "৫.২৫ কিমি"),
            correctIndex = 1,
            explanationBn = "পদ্মা বহুমুখী সেতুর মূল দৈর্ঘ্য ৬.১৫ কিলোমিটার।"
        ),
        QuizQuestion(
            id = "bd_5",
            category = QuizCategory.BANGLADESH,
            questionBn = "বাংলাদেশের দীর্ঘতম নদী কোনটি?",
            optionsBn = listOf("যমুনা", "পদ্মা", "মেঘনা", "কর্ণফুলী"),
            correctIndex = 2,
            explanationBn = "প্রবাহের দৈর্ঘ্য অনুযায়ী মেঘনা বাংলাদেশের দীর্ঘতম ও প্রশস্ততম নদী।"
        ),
        QuizQuestion(
            id = "sci_1",
            category = QuizCategory.SCIENCE,
            questionBn = "সূর্য থেকে পৃথিবীতে আলো আসতে প্রায় কত সময় লাগে?",
            optionsBn = listOf("৮ মিনিট ২০ সেকেন্ড", "২ মিনিট", "১৫ মিনিট", "১ ঘণ্টা"),
            correctIndex = 0,
            explanationBn = "সূর্য থেকে পৃথিবীতে আলো পৌঁছাতে প্রায় ৮ মিনিট ২০ সেকেন্ড (প্রায় ৫০০ সেকেন্ড) সময় লাগে।"
        ),
        QuizQuestion(
            id = "sci_2",
            category = QuizCategory.SCIENCE,
            questionBn = "মানবদেহের সবচেয়ে বড় অভ্যন্তরীণ অঙ্গ কোনটি?",
            optionsBn = listOf("হৃৎপিণ্ড", "ফুসফুস", "যকৃৎ (লিভার)", "বৃক্ক"),
            correctIndex = 2,
            explanationBn = "যকৃৎ বা লিভার মানবদেহের সবচেয়ে বড় অভ্যন্তরীণ অঙ্গ ও গ্রন্থি।"
        ),
        QuizQuestion(
            id = "sci_3",
            category = QuizCategory.SCIENCE,
            questionBn = "পানির রাসায়নিক সংকেত কোনটি?",
            optionsBn = listOf("CO₂", "H₂O", "O₂", "NaCl"),
            correctIndex = 1,
            explanationBn = "দুটি হাইড্রোজেন ও একটি অক্সিজেন পরমাণু মিলে পানির অণু (H₂O) গঠিত হয়।"
        ),
        QuizQuestion(
            id = "sci_4",
            category = QuizCategory.SCIENCE,
            questionBn = "সৌরজগতের কোন গ্রহটিকে ‘লাল গ্রহ’ বলা হয়?",
            optionsBn = listOf("শুক্র", "বুধ", "মঙ্গল", "বৃহস্পতি"),
            correctIndex = 2,
            explanationBn = "পৃষ্ঠে প্রচুর আয়রন অক্সাইড থাকার কারণে মঙ্গল গ্রহকে লাল দেখায়।"
        ),
        QuizQuestion(
            id = "sci_5",
            category = QuizCategory.SCIENCE,
            questionBn = "উদ্ভিদ কোন প্রক্রিয়ায় নিজের খাদ্য নিজে তৈরি করে?",
            optionsBn = listOf("শ্বসন", "সালোকসংশ্লেষণ", "প্রস্বেদন", "অভিস্রবণ"),
            correctIndex = 1,
            explanationBn = "সূর্যালোক ও ক্লোরোফিলের উপস্থিতিতে সালোকসংশ্লেষণ প্রক্রিয়ায় উদ্ভিদ খাদ্য তৈরি করে।"
        ),
        QuizQuestion(
            id = "tech_1",
            category = QuizCategory.TECH,
            questionBn = "কম্পিউটারের মস্তিষ্ক (Brain of Computer) কাকে বলা হয়?",
            optionsBn = listOf("RAM", "CPU", "GPU", "Hard Disk"),
            correctIndex = 1,
            explanationBn = "Central Processing Unit (CPU) কম্পিউটারের সকল গাণিতিক ও যৌক্তিক কাজ পরিচালনা করে।"
        ),
        QuizQuestion(
            id = "tech_2",
            category = QuizCategory.TECH,
            questionBn = "১ বাইট (Byte) সমান কত বিট (Bit)?",
            optionsBn = listOf("৪ বিট", "৮ বিট", "১৬ বিট", "৩২ বিট"),
            correctIndex = 1,
            explanationBn = "ডিজিটাল কম্পিউটিংয়ে ৮ বিট মিলে ১ বাইট গঠিত হয়।"
        ),
        QuizQuestion(
            id = "tech_3",
            category = QuizCategory.TECH,
            questionBn = "Android অপারেটিং সিস্টেম মূলত কোন কার্নেলের ওপর ভিত্তি করে তৈরি?",
            optionsBn = listOf("Windows NT", "Linux", "Darwin", "FreeBSD"),
            correctIndex = 1,
            explanationBn = "অ্যান্ড্রয়েড একটি পরিবর্তিত লিনাক্স (Linux) কার্নেলের ওপর নির্মিত।"
        ),
        QuizQuestion(
            id = "tech_4",
            category = QuizCategory.TECH,
            questionBn = "HTTP-এর পূর্ণরূপ কী?",
            optionsBn = listOf(
                "HyperText Transfer Protocol",
                "High Tech Transmission Process",
                "Hyperlink Text Transport Path",
                "Home Tool Transfer Protocol"
            ),
            correctIndex = 0,
            explanationBn = "HTTP হলো ওয়েব ব্রাউজার ও সার্ভারের মধ্যে ডেটা আদান-প্রদানের প্রোটোকল।"
        ),
        QuizQuestion(
            id = "tech_5",
            category = QuizCategory.TECH,
            questionBn = "আধুনিক অ্যান্ড্রয়েড অ্যাপ উন্নয়নে গুগলের পছন্দের প্রোগ্রামিং ভাষা কোনটি?",
            optionsBn = listOf("Swift", "Kotlin", "Ruby", "PHP"),
            correctIndex = 1,
            explanationBn = "Kotlin হলো অ্যান্ড্রয়েড ডেভেলপমেন্টের জন্য গুগলের অফিসিয়াল ফার্স্ট-ক্লাস ভাষা।"
        ),
        QuizQuestion(
            id = "gen_1",
            category = QuizCategory.GENERAL,
            questionBn = "প্রতিদিন সকালে ঘুম থেকে উঠে কাজ গুছিয়ে নেওয়ার সবচেয়ে কার্যকর অভ্যাস কোনটি?",
            optionsBn = listOf(
                "নির্দিষ্ট রুটিন ও অ্যালার্ম অনুসরণ করা",
                "অনিয়মিত ঘুম",
                "একসাথে সব কাজ শুরু করা",
                "পরিকল্পনা ছাড়া দিন শুরু করা"
            ),
            correctIndex = 0,
            explanationBn = "স্পষ্ট রুটিন ও সময়ানুবর্তিতা মনোযোগ ও কর্মক্ষমতা বহুগুণ বাড়িয়ে দেয়।"
        ),
        QuizQuestion(
            id = "gen_2",
            category = QuizCategory.GENERAL,
            questionBn = "একটি অধিবর্ষে (Leap Year) মোট কত দিন থাকে?",
            optionsBn = listOf("৩৬৪ দিন", "৩৬৫ দিন", "৩৬৬ দিন", "৩৬০ দিন"),
            correctIndex = 2,
            explanationBn = "অধিবর্ষে ফেব্রুয়ারি মাস ২৯ দিনে হওয়ায় মোট ৩৬৬ দিন থাকে।"
        ),
        QuizQuestion(
            id = "gen_3",
            category = QuizCategory.GENERAL,
            questionBn = "বিশ্বের বৃহত্তম মহাসাগর কোনটি?",
            optionsBn = listOf("আটলান্টিক মহাসাগর", "ভারত মহাসাগর", "প্রশান্ত মহাসাগর", "আর্কটিক মহাসাগর"),
            correctIndex = 2,
            explanationBn = "প্রশান্ত মহাসাগর পৃথিবীর মোট জলভাগের প্রায় অর্ধেক জুড়ে বিস্তৃত।"
        ),
        QuizQuestion(
            id = "gen_4",
            category = QuizCategory.GENERAL,
            questionBn = "পড়াশোনায় মনোযোগ বাড়ানোর ‘পমোডোরো টেকনিক’-এ সাধারণত কত মিনিট একটানা পড়া হয়?",
            optionsBn = listOf("১০ মিনিট", "২৫ মিনিট", "৯০ মিনিট", "১২০ মিনিট"),
            correctIndex = 1,
            explanationBn = "পমোডোরো টেকনিকে ২৫ মিনিট পূর্ণ মনোযোগে কাজের পর ৫ মিনিট বিরতি নেওয়া হয়।"
        ),
        QuizQuestion(
            id = "gen_5",
            category = QuizCategory.GENERAL,
            questionBn = "বিশ্ব স্বাস্থ্য সংস্থার মতে একজন প্রাপ্তবয়স্ক মানুষের প্রতিদিন গড়ে কত ঘণ্টা ঘুম প্রয়োজন?",
            optionsBn = listOf("৩–৪ ঘণ্টা", "৭–৯ ঘণ্টা", "১২–১৪ ঘণ্টা", "২–৩ ঘণ্টা"),
            correctIndex = 1,
            explanationBn = "সুস্থ মস্তিষ্ক ও দেহের জন্য প্রতিদিন ৭ থেকে ৯ ঘণ্টা নিরবচ্ছিন্ন ঘুম জরুরি।"
        )
    )

    fun questionsFor(category: QuizCategory, limit: Int = 8): List<QuizQuestion> {
        val pool = if (category == QuizCategory.ALL) {
            allQuestions
        } else {
            allQuestions.filter { it.category == category }
        }
        return pool.shuffled().take(limit.coerceAtMost(pool.size))
    }
}
