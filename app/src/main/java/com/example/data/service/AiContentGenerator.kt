package com.example.data.service

import com.example.BuildConfig
import com.example.data.model.ProjectEntity
import com.example.data.remote.Content
import com.example.data.remote.GenerateContentRequest
import com.example.data.remote.Part
import com.example.data.remote.GeminiRemoteDataSource
import com.example.data.remote.RetrofitGeminiRemoteDataSource

enum class GeneratedContentType(val displayNameRes: Int) {
    GITHUB_README(com.example.R.string.content_type_readme),
    PORTFOLIO_SUMMARY(com.example.R.string.content_type_portfolio_summary),
    RELEASE_NOTES(com.example.R.string.content_type_release_notes),
    APP_STORE_DESCRIPTION(com.example.R.string.content_type_app_store_desc),
    SOCIAL_MEDIA_CAPTION(com.example.R.string.content_type_social_caption),
    DEMO_VIDEO_SCRIPT(com.example.R.string.content_type_demo_script),
    RELEASE_PACK(com.example.R.string.content_type_release_pack)
}

enum class GenerationMode {
    AUTO,
    REMOTE_GEMINI,
    OFFLINE
}

enum class GenerationError {
    CONSENT_REQUIRED,
    API_KEY_MISSING,
    EMPTY_REMOTE_RESPONSE,
    NETWORK_FAILURE,
    REMOTE_SERVICE_FAILURE
}

enum class GenerationSource {
    REMOTE_GEMINI,
    OFFLINE_TEMPLATE
}

sealed class GenerationResult {
    data class Success(val content: String, val source: GenerationSource) : GenerationResult()
    data class OfflineFallback(val content: String, val error: GenerationError) : GenerationResult()
    data class Failure(val error: GenerationError, val details: String? = null) : GenerationResult()

    fun getOrNull(): String? {
        return when (this) {
            is Success -> content
            is OfflineFallback -> content
            is Failure -> null
        }
    }
}

data class GenerationOptions(
    val template: String = "GitHub Standard",
    val tone: String = "Professional",
    val sections: Set<String> = setOf(
        "Overview", "Problem", "Solution", "Features", "Tech Stack",
        "Architecture", "Challenges", "Fixes", "Testing Notes", "Version", "Portfolio Notes"
    ),
    val outputLanguage: String = "en",
    val generationMode: GenerationMode = GenerationMode.AUTO
)

interface AiContentGenerator {
    suspend fun generateContent(
        project: ProjectEntity, 
        contentType: GeneratedContentType, 
        options: GenerationOptions
    ): GenerationResult

    fun buildPrompt(
        project: ProjectEntity,
        contentType: GeneratedContentType,
        options: GenerationOptions
    ): String
}

class MockAiContentGenerator : AiContentGenerator {
    
    private fun formatSection(sectionName: String, project: ProjectEntity, tone: String, template: String, lang: String): String {
        val name = project.name.ifBlank { "Untitled Project" }
        val desc = project.description.ifBlank { "An innovative portfolio-ready application." }
        val problem = project.problemSolved.ifBlank { "The core developer experience required structuring." }
        val features = project.features.ifBlank { "Clean visual components, offline caching, modular architecture." }
        val tech = project.techStack.ifBlank { "Kotlin, Jetpack Compose, Room Database, StateFlow" }
        val challenges = project.challenges.ifBlank { "Managing network state volatility and local-remote state synchronization safely." }
        val fixes = project.fixes.ifBlank { "Implemented decoupled fallback service wrappers and asynchronous Flow streams." }
        val testNotes = project.testNotes.ifBlank { "Verified using Robolectric local JVM testing and screenshot verification tests." }
        val portfolioNotes = project.portfolioNotes.ifBlank { "Designed as a robust reference implementation showcasing clean architecture." }
        val version = project.version.ifBlank { "1.5.0" }
        val status = project.status

        val toneIntro = when (lang) {
            "zh" -> when (tone) {
                "Concise" -> "直接分析："
                "Technical" -> "架构分析与系统深入研究："
                "Beginner Friendly" -> "让我们简单拆解一下："
                "Product-focused" -> "价值主张与产品市场契合度："
                else -> "专业文档详情："
            }
            "ms" -> when (tone) {
                "Concise" -> "Analisis langsung:"
                "Technical" -> "Analisis seni bina & pendalaman sistemik:"
                "Beginner Friendly" -> "Mari kita ringkaskan secara mudah:"
                "Product-focused" -> "Cadangan nilai & kesesuaian pasaran produk:"
                else -> "Butiran dokumentasi profesional:"
            }
            else -> when (tone) {
                "Concise" -> "Direct analysis:"
                "Technical" -> "Architectural analysis & systemic deep-dive:"
                "Beginner Friendly" -> "Let's break this down simply:"
                "Product-focused" -> "Value proposition & product market fit:"
                else -> "Professional documentation details:"
            }
        }

        return when (sectionName) {
            "Overview" -> {
                when (lang) {
                    "zh" -> when (template) {
                        "Portfolio Case Study" -> "### 🏷️ 执行概要\n$toneIntro 本项目 **$name** 旨在展示卓越的工程实践。$desc\n\n"
                        "Technical Deep Dive" -> "### 🛠️ 系统概述与范式\n$toneIntro **$name** 作为一个高保真参考实现。$desc 它展示了响应式 UI 编程、解耦业务领域以及坚实的本地持久化。\n\n"
                        "Recruiter Friendly" -> "### 🌟 一目了然（项目概述）\n$toneIntro **$name** 是一款可展示的移动应用程序：$desc\n\n"
                        "Startup Pitch" -> "### 🚀 宏伟蓝图（路演概述）\n$toneIntro 了解一下 **$name**！$desc 这款创新产品直接针对现代开发者生产力工作流。\n\n"
                        else -> "### 📌 项目概述\n$toneIntro **$name** 是 $desc 它目前在 **$status** 阶段运行。\n\n"
                    }
                    "ms" -> when (template) {
                        "Portfolio Case Study" -> "### 🏷️ Ringkasan Eksekutif\n$toneIntro Projek ini, **$name**, direka khusus untuk mempamerkan amalan kejuruteraan elit. $desc\n\n"
                        "Technical Deep Dive" -> "### 🛠️ Gambaran Keseluruhan Sistem & Paradigma\n$toneIntro **$name** berfungsi sebagai pelaksanaan rujukan kesetiaan tinggi. $desc Ia menunjukkan pengaturcaraan UI reaktif, domain perniagaan nyahganding, dan ketahanan setempat yang kukuh.\n\n"
                        "Recruiter Friendly" -> "### 🌟 Sepintas Lalu\n$toneIntro **$name** ialah aplikasi mudah alih sedia untuk pameran: $desc\n\n"
                        "Startup Pitch" -> "### 🚀 Gambaran Besar\n$toneIntro Kenali **$name**! $desc Produk inovatif ini menyasarkan aliran kerja produktiviti pembangun moden secara langsung.\n\n"
                        else -> "### 📌 Gambaran Keseluruhan Projek\n$toneIntro **$name** ialah $desc Ia kini beroperasi di bawah peringkat **$status**.\n\n"
                    }
                    else -> when (template) {
                        "Portfolio Case Study" -> "### 🏷️ Executive Overview\n$toneIntro This project, **$name**, is designed specifically to showcase elite engineering practices. $desc\n\n"
                        "Technical Deep Dive" -> "### 🛠️ System Overview & Paradigm\n$toneIntro **$name** serves as a high-fidelity reference implementation. $desc It demonstrates reactive UI programming, decoupled business domains, and solid local persistence.\n\n"
                        "Recruiter Friendly" -> "### 🌟 At a Glance (Overview)\n$toneIntro **$name** is a showcase-ready mobile application: $desc\n\n"
                        "Startup Pitch" -> "### 🚀 The Big Picture (Pitch Overview)\n$toneIntro Meet **$name**! $desc This innovative product targets modern developer productivity workflows directly.\n\n"
                        else -> "### 📌 Project Overview\n$toneIntro **$name** is $desc It currently operates under the **$status** stage.\n\n"
                    }
                }
            }
            "Problem" -> {
                when (lang) {
                    "zh" -> when (template) {
                        "Portfolio Case Study" -> "### 🎯 挑战与目标\n$toneIntro *核心问题:* $problem 这在用户的日常工作流程中创造了一个关键摩擦点。\n\n"
                        "Technical Deep Dive" -> "### ⚡ 系统痛点（核心问题）\n$toneIntro *根本问题:* $problem 这会导致在网络配置不佳的情况下，计算开销增加、状态不匹配以及次优的用户体验。\n\n"
                        "Recruiter Friendly" -> "### ❓ 这解决了什么问题？\n$toneIntro 许多专业人士都会遇到这个重大挑战: $problem\n\n"
                        "Startup Pitch" -> "### 📉 市场需求（问题陈述）\n$toneIntro *市场痛点:* $problem 现有的传统应用程序无法优雅地解决这个问题，在市场中留下了重大的空白。\n\n"
                        else -> "### 💡 核心问题\n$toneIntro $problem\n\n"
                    }
                    "ms" -> when (template) {
                        "Portfolio Case Study" -> "### 🎯 Cabaran & Objektif\n$toneIntro *Masalah Utama:* $problem Ini mewujudkan titik geseran kritikal dalam aliran kerja harian pengguna.\n\n"
                        "Technical Deep Dive" -> "### ⚡ Isu Kritikal Sistem (Masalah)\n$toneIntro *Masalah Asas:* $problem Ini mengakibatkan overhed pengiraan yang tinggi, ketidakpadanan keadaan, dan pengalaman pengguna yang kurang memuaskan di bawah konfigurasi rangkaian yang tidak optimum.\n\n"
                        "Recruiter Friendly" -> "### ❓ Apakah masalah yang diselesaikan?\n$toneIntro Ramai profesional menghadapi cabaran besar ini: $problem\n\n"
                        "Startup Pitch" -> "### 📉 Keperluan Pasaran\n$toneIntro *Sebab Utama:* $problem Aplikasi sedia ada gagal menyelesaikan masalah ini dengan elegan, meninggalkan jurang besar dalam pasaran.\n\n"
                        else -> "### 💡 Masalah\n$toneIntro $problem\n\n"
                    }
                    else -> when (template) {
                        "Portfolio Case Study" -> "### 🎯 The Challenge & Objectives\n$toneIntro *Core Problem:* $problem This creates a critical friction point in the user's daily workflow.\n\n"
                        "Technical Deep Dive" -> "### ⚡ Systemic Pain Point (The Problem)\n$toneIntro *Underlying Problem:* $problem This results in elevated computational overhead, state mismatch, and subpar user experiences under suboptimal network configurations.\n\n"
                        "Recruiter Friendly" -> "### ❓ What problem does this solve?\n$toneIntro Many professionals encounter this major challenge: $problem\n\n"
                        "Startup Pitch" -> "### 📉 Market Need (Problem Statement)\n$toneIntro *The Pain Point:* $problem Existing legacy applications fail to solve this elegantly, leaving a major gap in the market.\n\n"
                        else -> "### 💡 The Problem\n$toneIntro $problem\n\n"
                    }
                }
            }
            "Solution" -> {
                when (lang) {
                    "zh" -> when (template) {
                        "Portfolio Case Study" -> "### 🔑 执行策略（解决方案）\n$toneIntro *战略方案:* $fixes 通过引入这些现代机制，我们成功实现了所有核心项目目标。\n\n"
                        "Technical Deep Dive" -> "### 🔧 架构决议（解决方案）\n$toneIntro *架构决议:* 我们实现了一个高度弹性的解决方案。$fixes 这种模式有效地缓解了同步冲突，并提供了线程安全操作。\n\n"
                        "Recruiter Friendly" -> "### ✅ 解决方案\n$toneIntro 我们通过构建智能移动应用程序解决了这个问题。具体如下: $fixes\n\n"
                        "Startup Pitch" -> "### 🎯 我们的价值主张（解决方案）\n$toneIntro 项目 **$name** 优雅地解决了这个痛点: $fixes\n\n"
                        else -> "### 🔑 解决方案\n$toneIntro $fixes\n\n"
                    }
                    "ms" -> when (template) {
                        "Portfolio Case Study" -> "### 🔑 Strategi Pelaksanaan (Penyelesaian)\n$toneIntro *Penyelesaian Strategik:* $fixes Dengan memperkenalkan mekanisme moden ini, kami berjaya mencapai semua matlamat teras projek.\n\n"
                        "Technical Deep Dive" -> "### 🔧 Resolusi Seni Bina (Penyelesaian)\n$toneIntro *Resolusi:* Kami melaksanakan penyelesaian yang sangat berdaya tahan. $fixes Corak ini berkesan mengurangkan konflik penyegerakan dan menyediakan operasi yang selamat untuk benang.\n\n"
                        "Recruiter Friendly" -> "### ✅ Penyelesaian\n$toneIntro Kami menyelesaikan masalah ini dengan membina aplikasi mudah alih pintar. Caranya: $fixes\n\n"
                        "Startup Pitch" -> "### 🎯 Cadangan Nilai Kami (Penyelesaian)\n$toneIntro Projek **$name** menyelesaikan isu ini secara elegan: $fixes\n\n"
                        else -> "### 🔑 Penyelesaian\n$toneIntro $fixes\n\n"
                    }
                    else -> when (template) {
                        "Portfolio Case Study" -> "### 🔑 Execution Strategy (The Solution)\n$toneIntro *Strategic Solution:* $fixes By introducing these modern mechanisms, we successfully achieved all core project goals.\n\n"
                        "Technical Deep Dive" -> "### 🔧 Architectural Resolution (The Solution)\n$toneIntro *Resolution:* We implemented a highly resilient solution. $fixes This pattern effectively mitigates synchronization conflicts and provides thread-safe operations.\n\n"
                        "Recruiter Friendly" -> "### ✅ The Solution\n$toneIntro We resolved the problem by building a smart mobile app. Here is how: $fixes\n\n"
                        "Startup Pitch" -> "### 🎯 Our Value Proposition (Solution)\n$toneIntro project **$name** resolves this pain point elegantly: $fixes\n\n"
                        else -> "### 🔑 Solution\n$toneIntro $fixes\n\n"
                    }
                }
            }
            "Features" -> {
                val featureList = features.split(",").map { "- **${it.trim()}**" }.joinToString("\n")
                when (lang) {
                    "zh" -> when (template) {
                        "Portfolio Case Study" -> "### 🔨 高影响交付成果\n$toneIntro 根据严格的标准评估，该应用程序实现了这些关键功能：\n$featureList\n\n"
                        "Technical Deep Dive" -> "### 🔬 核心规格与特性\n$toneIntro 子系统完全解耦。可见特性包括：\n$featureList\n\n"
                        "Recruiter Friendly" -> "### ✨ 关键能力（功能介绍）\n$toneIntro 以下是使该应用脱颖而出的精彩功能：\n$featureList\n\n"
                        "Startup Pitch" -> "### 💎 产品特性与亮点\n$toneIntro 为快速采用而构建的高价值功能：\n$featureList\n\n"
                        else -> "### ✨ 关键特性\n$toneIntro\n$featureList\n\n"
                    }
                    "ms" -> when (template) {
                        "Portfolio Case Study" -> "### 🔨 Penyampaian Berimpak Tinggi\n$toneIntro Dinilai berdasarkan kriteria yang ketat, aplikasi ini melaksanakan ciri-ciri utama ini:\n$featureList\n\n"
                        "Technical Deep Dive" -> "### 🔬 Spesifikasi & Ciri Teras\n$toneIntro Subsistem dinyahgandingkan sepenuhnya. Ciri-ciri utama termasuk:\n$featureList\n\n"
                        "Recruiter Friendly" -> "### ✨ Keupayaan Utama (Fungsi)\n$toneIntro Berikut adalah ciri-ciri menarik yang membuat aplikasi ini menonjol:\n$featureList\n\n"
                        "Startup Pitch" -> "### 💎 Ciri-ciri & Sorotan Produk\n$toneIntro Ciri-ciri bernilai tinggi dibina untuk penerimaan pantas:\n$featureList\n\n"
                        else -> "### ✨ Ciri-ciri Utama\n$toneIntro\n$featureList\n\n"
                    }
                    else -> when (template) {
                        "Portfolio Case Study" -> "### 🔨 High-Impact Deliverables\n$toneIntro Evaluated against strict criteria, the application implements these key features:\n$featureList\n\n"
                        "Technical Deep Dive" -> "### 🔬 Core Specifications & Features\n$toneIntro Subsystems are completely decoupled. The visible features include:\n$featureList\n\n"
                        "Recruiter Friendly" -> "### ✨ Key Capabilities (What it does)\n$toneIntro Here are the exciting features that make this app stand out:\n$featureList\n\n"
                        "Startup Pitch" -> "### 💎 Product Features & Highlights\n$toneIntro High-value features built for rapid adoption:\n$featureList\n\n"
                        else -> "### ✨ Key Features\n$toneIntro\n$featureList\n\n"
                    }
                }
            }
            "Tech Stack" -> {
                val techList = tech.split(",").map { "- **${it.trim()}**" }.joinToString("\n")
                when (lang) {
                    "zh" -> when (template) {
                        "Portfolio Case Study" -> "### 💻 技术基础设施\n$toneIntro 选择我们的技术栈以最大限度地提高可维护性和可扩展性：\n$techList\n\n"
                        "Technical Deep Dive" -> "### 💾 工程技术栈（解耦层）\n$toneIntro 我们选择了业界标准的工具，以实现最佳的内存效率、流畅的异步处理和关系缓存：\n$techList\n\n"
                        "Recruiter Friendly" -> "### 🛠️ 行业技能与技术栈\n$toneIntro 骄傲地使用行业一流标准技术构建：\n$techList\n\n"
                        "Startup Pitch" -> "### 🔋 技术基石\n$toneIntro 专为快速迭代、稳定性和快速部署周期而设计：\n$techList\n\n"
                        else -> "### 🛠️ 技术栈\n$toneIntro\n$techList\n\n"
                    }
                    "ms" -> when (template) {
                        "Portfolio Case Study" -> "### 💻 Infrastruktur Teknikal\n$toneIntro Dipilih untuk memaksimumkan kebolehlaksanaan dan kebolehskalaan, set kami terdiri daripada:\n$techList\n\n"
                        "Technical Deep Dive" -> "### 💾 Set Kejuruteraan (Lapisan Nyahganding)\n$toneIntro Kami memilih alatan standard industri untuk kecekapan memori maksimum, pengendalian async yang lancar, dan caching hubungan:\n$techList\n\n"
                        "Recruiter Friendly" -> "### 🛠️ Kemahiran Industri & Set Teknologi\n$toneIntro Dibina dengan bangganya menggunakan teknologi standard industri teratas:\n$techList\n\n"
                        "Startup Pitch" -> "### 🔋 Asas Teknologi\n$toneIntro Direka untuk lelaran pantas, kestabilan, dan kitaran pelancaran pantas:\n$techList\n\n"
                        else -> "### 🛠️ Set Teknologi\n$toneIntro\n$techList\n\n"
                    }
                    else -> when (template) {
                        "Portfolio Case Study" -> "### 💻 Technical Infrastructure\n$toneIntro Selected to maximize maintainability and scalability, our stack consists of:\n$techList\n\n"
                        "Technical Deep Dive" -> "### 💾 Engineering Stack (Decoupled Layers)\n$toneIntro We selected industry-standard tools for maximum memory efficiency, fluid async handling, and relational caching:\n$techList\n\n"
                        "Recruiter Friendly" -> "### 🛠️ Industry Skills & Tech Stack\n$toneIntro Proudly built using top industry-standard technologies:\n$techList\n\n"
                        "Startup Pitch" -> "### 🔋 Technology Foundation\n$toneIntro Designed for rapid iteration, stability, and fast deployment cycles:\n$techList\n\n"
                        else -> "### 🛠️ Tech Stack\n$toneIntro\n$techList\n\n"
                    }
                }
            }
            "Architecture" -> {
                when (lang) {
                    "zh" -> when (template) {
                        "Portfolio Case Study" -> "### 🏗️ 架构基础\n$toneIntro 采用解耦的 **Model-View-ViewModel (MVVM)** 模式，业务流程完全通过集中的 Repository 层进行管理，促进了松耦合和坚实的关注点分离。\n\n"
                        "Technical Deep Dive" -> "### 🏗️ 高级 MVVM 与本地 Room 架构\n$toneIntro 结合 Jetpack Compose 实现单向数据流 (UDF)。状态在视图模型中以 Kotlin **StateFlow** 的形式发射，而数据层则通过线程安全的 Room SQLite 查询进行通信，从而优化内存占用和磁盘 I/O。\n\n"
                        "Recruiter Friendly" -> "### 🏗️ 专业设计模式\n$toneIntro 使用专业的 Android 开发标准构建，确保代码易于阅读、测试、扩展和维护。\n\n"
                        "Startup Pitch" -> "### 🏗️ 可扩展系统设计\n$toneIntro 采用模块化架构设计，使应用程序能够随着用户需求的增长而流畅地扩展，而无需昂贵的重构。\n\n"
                        else -> "### 🏗️ 架构设计\n$toneIntro 该项目实现了标准的 Model-View-ViewModel (MVVM) 架构以及离线优先的 repository 缓存系统。\n\n"
                    }
                    "ms" -> when (template) {
                        "Portfolio Case Study" -> "### 🏗️ Asas Seni Bina\n$toneIntro Menggunakan corak **Model-View-ViewModel (MVVM)** yang dinyahgandingkan, aliran perniagaan diuruskan sepenuhnya melalui lapisan Repository berpusat, menggalakkan gandingan longgar dan pemisahan fungsi yang kukuh.\n\n"
                        "Technical Deep Dive" -> "### 🏗️ MVVM Lanjutan & Skim Room Tempatan\n$toneIntro Melaksanakan aliran data sehala (UDF) dengan Jetpack Compose. Keadaan dipancarkan sebagai **StateFlow** Kotlin dalam model pandangan, manakala lapisan data berkomunikasi melalui pertanyaan Room SQLite yang selamat untuk benang, mengoptimumkan ruang memori dan I/O cakera.\n\n"
                        "Recruiter Friendly" -> "### 🏗️ Corak Reka Bentuk Profesional\n$toneIntro Dibina menggunakan standard pembangunan Android profesional, memastikan kod mudah dibaca, diuji, dikembangkan, dan diselenggara.\n\n"
                        "Startup Pitch" -> "### 🏗️ Reka Bentuk Sistem Boleh Skala\n$toneIntro Direka dengan seni bina modular yang membolehkan aplikasi berkembang dengan lancar apabila permintaan pengguna meningkat tanpa menulis semula kod semula.\n\n"
                        else -> "### 🏗️ Seni Bina\n$toneIntro Projek ini melaksanakan seni bina Model-View-ViewModel (MVVM) standard dengan sistem caching repository pertama-luar talian.\n\n"
                    }
                    else -> when (template) {
                        "Portfolio Case Study" -> "### 🏗️ Architectural Foundations\n$toneIntro Utilizing a decoupled **Model-View-ViewModel (MVVM)** pattern, business flow is fully managed through a centralized Repository layer, promoting loose coupling and solid separation of concerns.\n\n"
                        "Technical Deep Dive" -> "### 🏗️ Advanced MVVM & Local Room Scheme\n$toneIntro Implements unidirectional data flow (UDF) with Jetpack Compose. State is emitted as a Kotlin **StateFlow** within view models, while data layers communicate through thread-safe Room SQLite queries, optimizing memory footprint and disk I/O.\n\n"
                        "Recruiter Friendly" -> "### 🏗️ Professional Design Patterns\n$toneIntro Built using professional Android development standards, ensuring the code is easy to read, test, expand, and maintain.\n\n"
                        "Startup Pitch" -> "### 🏗️ Scalable System Design\n$toneIntro Designed with modular architectures that allow the app to scale fluidly as user demand grows without costly rewrites.\n\n"
                        else -> "### 🏗️ Architecture\n$toneIntro The project implements standard Model-View-ViewModel (MVVM) architecture with an offline-first repository caching system.\n\n"
                    }
                }
            }
            "Challenges" -> {
                when (lang) {
                    "zh" -> when (template) {
                        "Portfolio Case Study" -> "### 🧠 主要障碍与工程难关\n$toneIntro *技术挑战:* $challenges 这需要一丝不苟的诊断分析和状态隔离。\n\n"
                        "Technical Deep Dive" -> "### ⚡ 性能瓶颈与竞态条件（遭遇挑战）\n$toneIntro *技术瓶颈:* $challenges 在高压力下，这会导致阻塞主线程锁和同步延迟。\n\n"
                        "Recruiter Friendly" -> "### 💪 面对的最大挑战\n$toneIntro *我们克服的障碍:* 我们遇到了一个重大的技术难题：$challenges\n\n"
                        "Startup Pitch" -> "### 📈 风险缓解方案（遭遇挑战）\n$toneIntro *产品挑战:* 我们确定并成功解决了潜在的摩擦点：$challenges\n\n"
                        else -> "### 🧠 遇到挑战\n$toneIntro $challenges\n\n"
                    }
                    "ms" -> when (template) {
                        "Portfolio Case Study" -> "### 🧠 Halangan Utama & Kekangan Kejuruteraan\n$toneIntro *Cabaran Teknikal:* $challenges Ini memerlukan pemprofilan diagnostik yang teliti dan pengasingan keadaan.\n\n"
                        "Technical Deep Dive" -> "### ⚡ Kekangan Prestasi (Cabaran)\n$toneIntro *Kekangan:* $challenges Di bawah bebanan tinggi, ini menyebabkan kunci benang utama tersekat dan kelewatan penyegerakan.\n\n"
                        "Recruiter Friendly" -> "### 💪 Cabaran Terbesar\n$toneIntro *Cabaran diatasi:* Kami menghadapi halangan teknikal yang besar: $challenges\n\n"
                        "Startup Pitch" -> "### 📈 Mitigasi Risiko (Cabaran)\n$toneIntro *Cabaran Produk:* Kami mengenal pasti dan berjaya menyelesaikan potensi titik geseran: $challenges\n\n"
                        else -> "### 🧠 Cabaran\n$toneIntro $challenges\n\n"
                    }
                    else -> when (template) {
                        "Portfolio Case Study" -> "### 🧠 Key Obstacles & Engineering Hurdles\n$toneIntro *Technical Challenge:* $challenges This required meticulous diagnostic profiling and state isolation.\n\n"
                        "Technical Deep Dive" -> "### ⚡ Bottlenecks & Race Conditions (Challenges)\n$toneIntro *Bottleneck:* $challenges Under high stress, this caused blocking main-thread locks and synchronization delays.\n\n"
                        "Recruiter Friendly" -> "### 💪 Toughest Challenge Faced\n$toneIntro *What we overcame:* We hit a significant technical hurdle: $challenges\n\n"
                        "Startup Pitch" -> "### 📈 Risk Mitigation (Challenges)\n$toneIntro *Product Challenge:* We identified and successfully addressed a potential friction point: $challenges\n\n"
                        else -> "### 🧠 Challenges\n$toneIntro $challenges\n\n"
                    }
                }
            }
            "Fixes" -> {
                when (lang) {
                    "zh" -> when (template) {
                        "Portfolio Case Study" -> "### 🔧 战略解决方案（修复过程）\n$toneIntro *解决方案:* $fixes 这完全解决了瓶颈问题，并将整体内存泄漏指标保持在绝对零的水平。\n\n"
                        "Technical Deep Dive" -> "### 🔧 性能调优与重构（修复过程）\n$toneIntro *性能优化详情:* $fixes 这减少了执行延迟，避免了冗余操作，并保证了数据一致性。\n\n"
                        "Recruiter Friendly" -> "### 🛠️ 我们的解决之道\n$toneIntro *我们的解决办法:* 我们设计了一个可靠的修复方案: $fixes 这带来了极佳且稳定的用户体验。\n\n"
                        "Startup Pitch" -> "### 🏆 产品成功与修复\n$toneIntro *修复方案:* 我们成功优化了此工作流程: $fixes 这能为我们的目标用户提供直接价值。\n\n"
                        else -> "### 🔧 修复过程\n$toneIntro $fixes\n\n"
                    }
                    "ms" -> when (template) {
                        "Portfolio Case Study" -> "### 🔧 Strategi Penyelesaian (Pembaikan)\n$toneIntro *Resolusi:* $fixes Ini menyelesaikan kekangan sepenuhnya dan memastikan indeks kebocoran memori pada tahap sifar mutlak.\n\n"
                        "Technical Deep Dive" -> "### 🔧 Penalaan Prestasi & Penstrukturan Semula (Pembaikan)\n$toneIntro *Butiran Optimasi:* $fixes Ini mengurangkan kependaman pelaksanaan, mengelakkan operasi berlebihan, dan menjamin konsistensi data.\n\n"
                        "Recruiter Friendly" -> "### 🛠️ Cara Kami Selesaikan\n$toneIntro *Penyelesaian Kami:* Kami membina pembaikan yang kukuh: $fixes Ini menghasilkan pengalaman pengguna yang sangat stabil.\n\n"
                        "Startup Pitch" -> "### 🏆 Kejayaan Produk & Pembaikan\n$toneIntro *Resolusi:* Kami berjaya mengoptimumkan aliran kerja ini: $fixes Ini memberikan nilai segera kepada pengguna sasaran kami.\n\n"
                        else -> "### 🔧 Pembaikan\n$toneIntro $fixes\n\n"
                    }
                    else -> when (template) {
                        "Portfolio Case Study" -> "### 🔑 Execution Strategy (The Solution)\n$toneIntro *Strategic Solution:* $fixes By introducing these modern mechanisms, we successfully achieved all core project goals.\n\n"
                        "Technical Deep Dive" -> "### 🔧 Architectural Resolution (The Solution)\n$toneIntro *Resolution:* We implemented a highly resilient solution. $fixes This pattern effectively mitigates synchronization conflicts and provides thread-safe operations.\n\n"
                        "Recruiter Friendly" -> "### ✅ The Solution\n$toneIntro We resolved the problem by building a smart mobile app. Here is how: $fixes\n\n"
                        "Startup Pitch" -> "### 🎯 Our Value Proposition (Solution)\n$toneIntro project **$name** resolves this pain point elegantly: $fixes\n\n"
                        else -> "### 🔑 Solution\n$toneIntro $fixes\n\n"
                    }
                }
            }
            "Testing Notes" -> {
                when (lang) {
                    "zh" -> when (template) {
                        "Portfolio Case Study" -> "### 🔬 质量保证与测试指标\n$toneIntro $testNotes 这可确保在进行任何部署之前能够立即识别出回归缺陷。\n\n"
                        "Technical Deep Dive" -> "### 🔬 本地 JVM 和 Mock 验证（测试）\n$toneIntro $testNotes 使用标准的 JUnit/Robolectric 框架配置离线单元测试断言，以隔离业务逻辑。\n\n"
                        "Recruiter Friendly" -> "### 🔬 测试与可靠性\n$toneIntro $testNotes 代码经过了全面测试，以确保没有意外的崩溃或缺陷。\n\n"
                        "Startup Pitch" -> "### 🔬 部署就绪状态（测试）\n$toneIntro $testNotes 经过彻底测试，完全符合标准的生产版本发布质量栏。\n\n"
                        else -> "### 🔬 测试记录\n$toneIntro $testNotes\n\n"
                    }
                    "ms" -> when (template) {
                        "Portfolio Case Study" -> "### 🔬 Jaminan Kualiti & Metrik Ujian\n$toneIntro $testNotes Ini memastikan regresi dikenal pasti serta-merta sebelum sebarang pelancaran.\n\n"
                        "Technical Deep Dive" -> "### 🔬 Verifikasi JVM Tempatan & Mock (Ujian)\n$toneIntro $testNotes Mengkonfigurasi asersi ujian unit luar talian menggunakan rangka kerja JUnit/Robolectric standard untuk mengasingkan logik perniagaan.\n\n"
                        "Recruiter Friendly" -> "### 🔬 Ujian & Kebolehpercayaan\n$toneIntro $testNotes Kod tersebut telah diuji sepenuhnya untuk memastikan tiada kemalangan atau pepijat yang tidak dijangka.\n\n"
                        "Startup Pitch" -> "### 🔬 Kesediaan Pelancaran (Ujian)\n$toneIntro $testNotes Diuji secara menyeluruh untuk memenuhi standard kualiti pelancaran pengeluaran.\n\n"
                        else -> "### 🔬 Nota Ujian\n$toneIntro $testNotes\n\n"
                    }
                    else -> when (template) {
                        "Portfolio Case Study" -> "### 🔬 Quality Assurance & Testing Metrics\n$toneIntro $testNotes This ensures regressions are identified instantly before any deployment.\n\n"
                        "Technical Deep Dive" -> "### 🔬 Local JVM & Mock Verification (Testing)\n$toneIntro $testNotes Configured offline unit test assertions using standard JUnit/Robolectric frameworks to isolate business logic.\n\n"
                        "Recruiter Friendly" -> "### 🔬 Testing & Reliability\n$toneIntro $testNotes The code has been fully tested to make sure there are no unexpected crashes or bugs.\n\n"
                        "Startup Pitch" -> "### 🔬 Deployment Readiness (Testing)\n$toneIntro $testNotes Tested thoroughly to meet standard production release quality bars.\n\n"
                        else -> "### 🔬 Testing Notes\n$toneIntro $testNotes\n\n"
                    }
                }
            }
            "Version" -> {
                when (lang) {
                    "zh" -> when (template) {
                        "Portfolio Case Study" -> "### 📦 分发与发布状态\n- **当前版本:** `v$version`\n- **项目状态:** $status\n- **发布周期:** 持续集成就绪\n\n"
                        "Technical Deep Dive" -> "### 📦 构建清单详情\n- **Compile Sdk Version:** 34\n- **目标版本:** `v$version`\n- **本地状态:** $status\n\n"
                        "Recruiter Friendly" -> "### 📦 应用版本信息\n- **活跃版本:** `v$version`\n- **当前阶段:** 已完成并准备好展示\n\n"
                        "Startup Pitch" -> "### 📦 产品路线图与发布\n- **测试版发布版本:** `v$version`\n- **状态:** 市场就绪的原型\n\n"
                        else -> "### 📦 版本信息\n- **当前版本:** `v$version`\n- **当前状态:** $status\n\n"
                    }
                    "ms" -> when (template) {
                        "Portfolio Case Study" -> "### 📦 Pengedaran & Keadaan Pelepasan\n- **Versi Terkini:** `v$version`\n- **Status Projek:** $status\n- **Kitaran Pelepasan:** Sedia untuk Penyepaduan Berterusan\n\n"
                        "Technical Deep Dive" -> "### 📦 Butiran Manifes Binaan\n- **Compile Sdk Version:** 34\n- **Versi Sasaran:** `v$version`\n- **Status Tempatan:** $status\n\n"
                        "Recruiter Friendly" -> "### 📦 Maklumat Versi Aplikasi\n- **Versi Aktif:** `v$version`\n- **Tahap Semasa:** Selesai & sedia untuk pameran\n\n"
                        "Startup Pitch" -> "### 📦 Pelepasan & Hala Tuju Produk\n- **Versi Pelancaran Beta:** `v$version`\n- **Status:** Prototip sedia untuk pasaran\n\n"
                        else -> "### 📦 Versi\n- **Versi Terkini:** `v$version`\n- **Status:** $status\n\n"
                    }
                    else -> when (template) {
                        "Portfolio Case Study" -> "### 📦 Distribution & Release State\n- **Current Version:** `v$version`\n- **Project Status:** $status\n- **Release Cycle:** Continuous Integration ready\n\n"
                        "Technical Deep Dive" -> "### 📦 Build Manifest Details\n- **Compile Sdk Version:** 34\n- **Target Version:** `v$version`\n- **Local Stage:** $status\n\n"
                        "Recruiter Friendly" -> "### 📦 App Version Info\n- **Active Version:** `v$version`\n- **Current Stage:** Completed & ready for showcase\n\n"
                        "Startup Pitch" -> "### 📦 Product Roadmap & Release\n- **Beta Launch Version:** `v$version`\n- **Status:** Market-ready prototype\n\n"
                        else -> "### 📦 Version\n- **Current Version:** `v$version`\n- **Status:** $status\n\n"
                    }
                }
            }
            "Portfolio Notes" -> {
                when (lang) {
                    "zh" -> when (template) {
                        "Portfolio Case Study" -> "### 💼 核心总结与经验教训\n$toneIntro $portfolioNotes 这证明了在现实资源约束下执行简洁设计的能力。\n\n"
                        "Technical Deep Dive" -> "### 💼 架构经验总结\n$toneIntro $portfolioNotes 展示了对单向数据流、离线数据库索引和现代 Android 运行时环境的深刻理解。\n\n"
                        "Recruiter Friendly" -> "### 💼 面试核心要点\n$toneIntro $portfolioNotes 专业级软件开发的一个绝佳示例，展示了对细节的高度关注。\n\n"
                        "Startup Pitch" -> "### 💼 商业总结\n$toneIntro $portfolioNotes 一个具有高增长潜力的优秀基础，已为未来的功能迭代和市场扩张做好准备。\n\n"
                        else -> "### 💼 规格书备注\n$toneIntro $portfolioNotes\n\n"
                    }
                    "ms" -> when (template) {
                        "Portfolio Case Study" -> "### 💼 Pengajaran Utama Portfolio\n$toneIntro $portfolioNotes Ini membuktikan keupayaan untuk melaksanakan reka bentuk bersih di bawah kekangan sumber yang realistik.\n\n"
                        "Technical Deep Dive" -> "### 💼 Rumusan Seni Bina\n$toneIntro $portfolioNotes Mempamerkan pemahaman mendalam tentang Aliran Data Sehala (UDF), indeks pangkalan data luar talian, dan persekitaran runtime Android moden.\n\n"
                        "Recruiter Friendly" -> "### 💼 Pengajaran Utama untuk Temu Duga\n$toneIntro $portfolioNotes Contoh hebat pembangunan perisian profesional yang menunjukkan perhatian yang kuat terhadap perperincian.\n\n"
                        "Startup Pitch" -> "### 💼 Pengajaran Perniagaan\n$toneIntro $portfolioNotes Asas cemerlang yang dibina dengan potensi pertumbuhan yang tinggi, sedia untuk lelaran ciri masa depan dan pengembangan pasaran.\n\n"
                        else -> "### 💼 Nota Portfolio\n$toneIntro $portfolioNotes\n\n"
                    }
                    else -> when (template) {
                        "Portfolio Case Study" -> "### 💼 Key Portfolio Takeaways\n$toneIntro $portfolioNotes This proves the ability to execute clean designs under realistic resource constraints.\n\n"
                        "Technical Deep Dive" -> "### 💼 Architectural Takeaways\n$toneIntro $portfolioNotes Demonstrates master-level comprehension of Unidirectional Data Flow, offline database indexes, and modern Android runtime environments.\n\n"
                        "Recruiter Friendly" -> "### 💼 Core Takeaways for Interviews\n$toneIntro $portfolioNotes A fantastic example of professional-grade software development that shows strong attention to detail.\n\n"
                        "Startup Pitch" -> "### 💼 Business Takeaways\n$toneIntro $portfolioNotes An excellent foundation built with high growth potential, ready for future feature iterations and market expansion.\n\n"
                        else -> "### 💼 Portfolio Notes\n$toneIntro $portfolioNotes\n\n"
                    }
                }
            }
            else -> ""
        }
    }

    override fun buildPrompt(
        project: ProjectEntity,
        contentType: GeneratedContentType,
        options: GenerationOptions
    ): String {
        return "[Local Offline Mock Mode] Prompt structure matching requested options:\n" +
                "Template Style: ${options.template}\n" +
                "Writing Tone: ${options.tone}\n" +
                "Included Sections: ${options.sections.joinToString(", ")}\n" +
                "Output Language: ${options.outputLanguage}"
    }

    fun generateContentRaw(
        project: ProjectEntity, 
        contentType: GeneratedContentType, 
        options: GenerationOptions
    ): String {
        val name = project.name.ifBlank { "Untitled Project" }
        val version = project.version.ifBlank { "1.5.0" }
        val lang = options.outputLanguage

        return when (contentType) {
            GeneratedContentType.GITHUB_README -> {
                val activeSections = listOf(
                    "Overview", "Problem", "Solution", "Features", "Tech Stack",
                    "Architecture", "Challenges", "Fixes", "Testing Notes", "Version", "Portfolio Notes"
                ).filter { it in options.sections }

                val sb = StringBuilder()
                sb.append("# $name 🛠️✨\n")
                sb.append(when (lang) {
                    "zh" -> "> **模板风格:** ${options.template} | **语气:** ${options.tone}\n\n"
                    "ms" -> "> **Gaya Templat:** ${options.template} | **Nada:** ${options.tone}\n\n"
                    else -> "> **Template:** ${options.template} | **Tone:** ${options.tone}\n\n"
                })

                for (section in activeSections) {
                    sb.append(formatSection(section, project, options.tone, options.template, lang))
                }

                sb.append(when (lang) {
                    "zh" -> "---\n*由 ProjectForge AI 生成并编译（模拟模式）*"
                    "ms" -> "---\n*Dijana dan dikompilasikan oleh ProjectForge AI (Mod Mock)*"
                    else -> "---\n*Generated and compiled by ProjectForge AI (Mock Mode)*"
                })
                sb.toString()
            }

            GeneratedContentType.PORTFOLIO_SUMMARY -> {
                val sb = StringBuilder()
                sb.append(when (lang) {
                    "zh" -> "# 项目组合案例研究: $name 💼\n> **案例样式:** ${options.template} | **语气:** ${options.tone}\n\n"
                    "ms" -> "# Kajian Kes Portfolio: $name 💼\n> **Gaya Kajian Kes:** ${options.template} | **Nada:** ${options.tone}\n\n"
                    else -> "# Portfolio Case Study: $name 💼\n> **Case Study Style:** ${options.template} | **Tone:** ${options.tone}\n\n"
                })
                val activeSections = listOf("Overview", "Problem", "Solution", "Features", "Tech Stack", "Challenges", "Fixes", "Portfolio Notes").filter { it in options.sections }
                for (section in activeSections) {
                    sb.append(formatSection(section, project, options.tone, options.template, lang))
                }
                sb.append(when (lang) {
                    "zh" -> "---\n*由 ProjectForge AI 生成（模拟案例研究）*"
                    "ms" -> "---\n*Dijana oleh ProjectForge AI (Mock Kajian Kes)*"
                    else -> "---\n*Generated by ProjectForge AI (Mock Case Study)*"
                })
                sb.toString()
            }

            GeneratedContentType.RELEASE_NOTES -> {
                val sb = StringBuilder()
                sb.append(when (lang) {
                    "zh" -> "# 版本说明 - $name (v$version) 📦\n> **发布模板:** ${options.template} | **语气:** ${options.tone}\n\n"
                    "ms" -> "# Nota Pelepasan - $name (v$version) 📦\n> **Templat Pelepasan:** ${options.template} | **Nada:** ${options.tone}\n\n"
                    else -> "# Release Notes - $name (v$version) 📦\n> **Release Template:** ${options.template} | **Tone:** ${options.tone}\n\n"
                })
                val activeSections = listOf("Overview", "Features", "Tech Stack", "Challenges", "Fixes", "Testing Notes", "Version").filter { it in options.sections }
                for (section in activeSections) {
                    sb.append(formatSection(section, project, options.tone, options.template, lang))
                }
                sb.append(when (lang) {
                    "zh" -> "---\n*由 ProjectForge AI 生成（模拟版本说明）*"
                    "ms" -> "---\n*Dijana oleh ProjectForge AI (Mock Nota Pelepasan)*"
                    else -> "---\n*Generated by ProjectForge AI (Mock Release Notes)*"
                })
                sb.toString()
            }

            GeneratedContentType.APP_STORE_DESCRIPTION -> {
                val sb = StringBuilder()
                sb.append(when (lang) {
                    "zh" -> "# $name - 应用商店描述 🌟\n> **营销样式:** ${options.template} | **语气:** ${options.tone}\n\n"
                    "ms" -> "# $name - Deskripsi App Store 🌟\n> **Gaya Pemasaran:** ${options.template} | **Nada:** ${options.tone}\n\n"
                    else -> "# $name - App Store Description 🌟\n> **Marketing Style:** ${options.template} | **Tone:** ${options.tone}\n\n"
                })
                val activeSections = listOf("Overview", "Problem", "Solution", "Features", "Tech Stack", "Version").filter { it in options.sections }
                for (section in activeSections) {
                    sb.append(formatSection(section, project, options.tone, options.template, lang))
                }
                sb.append(when (lang) {
                    "zh" -> "---\n*由 ProjectForge AI 生成（模拟应用商店上架文案）*"
                    "ms" -> "---\n*Dijana oleh ProjectForge AI (Mock Deskripsi App Store)*"
                    else -> "---\n*Generated by ProjectForge AI (Mock App Store Listing)*"
                })
                sb.toString()
            }

            GeneratedContentType.SOCIAL_MEDIA_CAPTION -> {
                val sb = StringBuilder()
                sb.append(when (lang) {
                    "zh" -> "🚀 隆重推出: **$name** (v$version)!\n> **社交媒体风格:** ${options.template} | **语气:** ${options.tone}\n\n"
                    "ms" -> "🚀 Melancarkan: **$name** (v$version)!\n> **Gaya Sosial:** ${options.template} | **Nada:** ${options.tone}\n\n"
                    else -> "🚀 Launching: **$name** (v$version)!\n> **Social Style:** ${options.template} | **Tone:** ${options.tone}\n\n"
                })
                val activeSections = listOf("Overview", "Problem", "Features", "Tech Stack", "Challenges", "Portfolio Notes").filter { it in options.sections }
                for (section in activeSections) {
                    sb.append(formatSection(section, project, options.tone, options.template, lang))
                }
                sb.append("#SoftwareEngineering #AndroidDev #PortfolioProject #CleanCode\n")
                sb.append(when (lang) {
                    "zh" -> "---\n*由 ProjectForge AI 生成（模拟社交媒体文案）*"
                    "ms" -> "---\n*Dijana oleh ProjectForge AI (Mock Catatan Sosial)*"
                    else -> "---\n*Generated by ProjectForge AI (Mock Social Caption)*"
                })
                sb.toString()
            }

            GeneratedContentType.DEMO_VIDEO_SCRIPT -> {
                val sb = StringBuilder()
                sb.append(when (lang) {
                    "zh" -> "# 演示视频脚本: $name 🎬\n> **视频风格:** ${options.template} | **语气:** ${options.tone}\n\n"
                    "ms" -> "# Skrip Video Demo: $name 🎬\n> **Gaya Video:** ${options.template} | **Nada:** ${options.tone}\n\n"
                    else -> "# Demo Video Script: $name 🎬\n> **Video Style:** ${options.template} | **Tone:** ${options.tone}\n\n"
                })
                sb.append(when (lang) {
                    "zh" -> "| 模块 | 描述 | 旁白与演示导引 |\n| --- | --- | --- |\n"
                    "ms" -> "| Bahagian | Deskripsi | Panduan Naratif |\n| --- | --- | --- |\n"
                    else -> "| Section | Description | Narrative Guide |\n| --- | --- | --- |\n"
                })
                val activeSections = listOf("Overview", "Problem", "Solution", "Features", "Tech Stack", "Challenges", "Fixes", "Testing Notes", "Version", "Portfolio Notes").filter { it in options.sections }
                for (section in activeSections) {
                    val content = formatSection(section, project, options.tone, options.template, lang)
                        .replace("\n", " ")
                        .replace("|", "\\|")
                    val sectionLabel = when (lang) {
                        "zh" -> when (section) {
                            "Overview" -> "概述"
                            "Problem" -> "核心问题"
                            "Solution" -> "解决方案"
                            "Features" -> "关键特性"
                            "Tech Stack" -> "技术栈"
                            "Challenges" -> "挑战"
                            "Fixes" -> "修复过程"
                            "Testing Notes" -> "测试记录"
                            "Version" -> "版本"
                            "Portfolio Notes" -> "备注"
                            else -> section
                        }
                        "ms" -> when (section) {
                            "Overview" -> "Gambaran"
                            "Problem" -> "Masalah"
                            "Solution" -> "Penyelesaian"
                            "Features" -> "Ciri-ciri"
                            "Tech Stack" -> "Set Teknologi"
                            "Challenges" -> "Cabaran"
                            "Fixes" -> "Pembaikan"
                            "Testing Notes" -> "Nota Ujian"
                            "Version" -> "Versi"
                            "Portfolio Notes" -> "Nota Portfolio"
                            else -> section
                        }
                        else -> section
                    }
                    sb.append("| **$sectionLabel** | ${options.template} Style | $content |\n")
                }
                sb.append(when (lang) {
                    "zh" -> "\n---\n*由 ProjectForge AI 生成（模拟视频脚本）*"
                    "ms" -> "\n---\n*Dijana oleh ProjectForge AI (Mock Skrip Video)*"
                    else -> "\n---\n*Generated by ProjectForge AI (Mock Video Script)*"
                })
                sb.toString()
            }

            GeneratedContentType.RELEASE_PACK -> {
                val sb = StringBuilder()
                sb.append(when (lang) {
                    "zh" -> "# 统一发布包: $name v$version 📦\n\n> 根据 v1.8.0 规范编译的统一发布包捆绑软件。\n\n"
                    "ms" -> "# Pek Pelepasan: $name v$version 📦\n\n> Pek Pelepasan Bersatu yang disusun mengikut spesifikasi v1.8.0.\n\n"
                    else -> "# Release Pack: $name v$version 📦\n\n> Compiled unified Release Pack Bundle under v1.8.0 specification.\n\n"
                })
                val activeSections = listOf(
                    "Overview", "Problem", "Solution", "Features", "Tech Stack",
                    "Challenges", "Fixes", "Testing Notes", "Version", "Portfolio Notes"
                ).filter { it in options.sections }
                for (section in activeSections) {
                    sb.append(formatSection(section, project, options.tone, options.template, lang))
                }
                sb.append(when (lang) {
                    "zh" -> "---\n*由 ProjectForge AI 生成（统一发布包）*"
                    "ms" -> "---\n*Dijana oleh ProjectForge AI (Pek Pelepasan Bersatu)*"
                    else -> "---\n*Generated by ProjectForge AI (Unified Release Pack)*"
                })
                sb.toString()
            }
        }
    }

    override suspend fun generateContent(
        project: ProjectEntity, 
        contentType: GeneratedContentType, 
        options: GenerationOptions
    ): GenerationResult {
        return GenerationResult.Success(generateContentRaw(project, contentType, options), GenerationSource.OFFLINE_TEMPLATE)
    }
}

class GeminiAiContentGenerator(
    private val fallbackGenerator: MockAiContentGenerator = MockAiContentGenerator(),
    var isConsentAccepted: () -> Boolean = { false },
    private val remoteDataSource: GeminiRemoteDataSource = RetrofitGeminiRemoteDataSource(),
    var isApiKeyConfigured: () -> Boolean = {
        val key = BuildConfig.GEMINI_API_KEY
        key.isNotBlank() && key != "MY_GEMINI_API_KEY"
    }
) : AiContentGenerator {

    override fun buildPrompt(
        project: ProjectEntity,
        contentType: GeneratedContentType,
        options: GenerationOptions
    ): String {
        return buildPromptForType(contentType, project, options)
    }

    override suspend fun generateContent(
        project: ProjectEntity, 
        contentType: GeneratedContentType, 
        options: GenerationOptions
    ): GenerationResult {
        if (options.generationMode == GenerationMode.OFFLINE) {
            val fallbackContent = fallbackGenerator.generateContentRaw(project, contentType, options)
            return GenerationResult.Success(fallbackContent, GenerationSource.OFFLINE_TEMPLATE)
        }

        val offline = !isConsentAccepted() || !isApiKeyConfigured()

        if (offline) {
            val fallbackContent = fallbackGenerator.generateContentRaw(project, contentType, options)
            val error = if (!isConsentAccepted()) {
                GenerationError.CONSENT_REQUIRED
            } else {
                GenerationError.API_KEY_MISSING
            }
            return GenerationResult.OfflineFallback(fallbackContent, error)
        }

        if (!isConsentAccepted()) {
            return GenerationResult.Failure(GenerationError.CONSENT_REQUIRED, "User consent is required for remote generation.")
        }

        if (!isApiKeyConfigured()) {
            return GenerationResult.Failure(GenerationError.API_KEY_MISSING, "API Key is missing for remote generation.")
        }

        val prompt = buildPromptForType(contentType, project, options)
        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt))))
        )

        return try {
            val response = remoteDataSource.generateContent(BuildConfig.GEMINI_API_KEY, request)
            val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (text.isNullOrBlank()) {
                GenerationResult.Failure(GenerationError.EMPTY_REMOTE_RESPONSE, "Empty response received from Gemini.")
            } else {
                GenerationResult.Success(text, GenerationSource.REMOTE_GEMINI)
            }
        } catch (e: java.io.IOException) {
            val fallbackContent = fallbackGenerator.generateContentRaw(project, contentType, options)
            GenerationResult.OfflineFallback(fallbackContent, GenerationError.NETWORK_FAILURE)
        } catch (e: Exception) {
            val fallbackContent = fallbackGenerator.generateContentRaw(project, contentType, options)
            GenerationResult.OfflineFallback(fallbackContent, GenerationError.REMOTE_SERVICE_FAILURE)
        }
    }

    private fun buildPromptForType(
        contentType: GeneratedContentType, 
        project: ProjectEntity, 
        options: GenerationOptions
    ): String {
        val baseDetails = """
            Project Name: ${project.name}
            Description: ${project.description}
            Problem Solved: ${project.problemSolved}
            Main Features: ${project.features}
            Tech Stack: ${project.techStack}
            Challenges faced: ${project.challenges}
            Fixes/Solutions: ${project.fixes}
            Test Result Notes: ${project.testNotes}
            Release Version: ${project.version}
            Portfolio Notes: ${project.portfolioNotes}
            Status: ${project.status}
        """.trimIndent()

        val languageDirectives = when (options.outputLanguage) {
            "zh" -> "IMPORTANT: You MUST write the entire output in Chinese (中文). However, keep technical framework names (such as Kotlin, Jetpack Compose, Room, MVVM, LiveData, StateFlow, Coroutines, etc.) and security or encryption algorithm names (such as AES-GCM, PBKDF2-HMAC-SHA256, etc.) in their original English form to maintain professional accuracy."
            "ms" -> "IMPORTANT: You MUST write the entire output in Bahasa Melayu (Malay). However, keep technical framework names (such as Kotlin, Jetpack Compose, Room, MVVM, LiveData, StateFlow, Coroutines, etc.) and security or encryption algorithm names (such as AES-GCM, PBKDF2-HMAC-SHA256, etc.) in their original English form to maintain professional accuracy."
            else -> "IMPORTANT: You MUST write the entire output in English."
        }

        val generationDirectives = """
            Template Style: ${options.template}
            Selected Writing Tone: ${options.tone}
            Included Sections: ${options.sections.joinToString(", ")}
            Output Language: ${options.outputLanguage}
            
            Please tailor your output following these requirements:
            1. Reflect the Selected Writing Tone ("${options.tone}") in the writing style (e.g. Concise should use shorter sentences, Technical should emphasize engineering terminology, etc.).
            2. Match the Template Style ("${options.template}") to structure the presentation format.
            3. Only include content related to these requested sections: ${options.sections.joinToString(", ")}.
            4. $languageDirectives
        """.trimIndent()

        return when (contentType) {
            GeneratedContentType.GITHUB_README -> """
                You are a technical documentation expert. Write an outstanding, professional GitHub README.md for the following project:
                $baseDetails
                
                $generationDirectives
                
                Ensure the Markdown document incorporates relevant headings for each of the specified sections.
            """.trimIndent()

            GeneratedContentType.PORTFOLIO_SUMMARY -> """
                You are a senior developer and portfolio curator. Create a compelling, professional portfolio case study summary for this project:
                $baseDetails
                
                $generationDirectives
                
                Focus on the business or user value, technical decisions, architecture, and the specific impact of the solutions implemented. Format nicely with markdown headings.
            """.trimIndent()

            GeneratedContentType.RELEASE_NOTES -> """
                You are a release manager. Generate structured, clean release notes for version ${project.version} of this project:
                $baseDetails
                
                $generationDirectives
                
                Include sections and format nicely.
            """.trimIndent()

            GeneratedContentType.APP_STORE_DESCRIPTION -> """
                You are an app store marketer. Create an engaging, copy-ready App Store / Google Play style store description for this project:
                $baseDetails
                
                $generationDirectives
                
                Keep the tone exciting yet professional.
            """.trimIndent()

            GeneratedContentType.SOCIAL_MEDIA_CAPTION -> """
                You are a tech influencer and developer advocate. Write an engaging LinkedIn / Twitter / Threads social media announcement caption for this project launch:
                $baseDetails
                
                $generationDirectives
                
                Include hashtags and stack highlights.
            """.trimIndent()

            GeneratedContentType.DEMO_VIDEO_SCRIPT -> """
                You are a developer creator. Write a highly engaging 1-2 minute walkthrough video script demonstrating this project:
                $baseDetails
                
                $generationDirectives
                
                Format as a 2-column or structured script with visual cues and narration spoken text.
            """.trimIndent()

            GeneratedContentType.RELEASE_PACK -> """
                You are a senior release engineer and product manager. Generate a comprehensive, high-quality unified Release Pack markdown document for version ${project.version} of this project:
                $baseDetails
                
                $generationDirectives
                
                Compile all sections (Overview, Problem, Solution, Features, Tech Stack, Challenges, Fixes, Testing, Portfolio Notes) into a master launch-ready package.
            """.trimIndent()
        }
    }
}
