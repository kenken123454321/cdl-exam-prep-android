# CDL試験対策（Google Cloud Digital Leader）

Google Cloud Digital Leader（**2026年8月12日改定 公式試験ガイド準拠**）の合格に向けた、完全オフライン動作の学習・模擬試験 Android アプリです。  
Jetpack Compose / Material 3 / Kotlin / DataStore Preferences で構築し、`compileSdk 36`・R8最適化・GitHub Actions CI に対応しています。

![Exam Guide](https://img.shields.io/badge/Exam_Guide-2026--08--12-1A73E8?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose_%26_Material_3-7F52FF?style=flat-square)
![Android SDK](https://img.shields.io/badge/Android-minSdk_26_%7C_targetSdk_36-3DDC84?style=flat-square)
![Release](https://img.shields.io/badge/Release-R8_Minify_%26_Shrink-00897B?style=flat-square)
![CI](https://img.shields.io/badge/CI-GitHub_Actions-2088FF?style=flat-square)

---

## APK ダウンロード（Android 実機インストール）

[![Download APK](https://img.shields.io/badge/Download_APK-Latest_Release-1A73E8?style=for-the-badge&logo=android&logoColor=white)](https://github.com/kenken123454321/cdl-exam-prep-android/releases/latest/download/cdl-exam-prep.apk)

- **最新 APK 直接ダウンロード**: [cdl-exam-prep.apk（GitHub Releases 最新版）](https://github.com/kenken123454321/cdl-exam-prep-android/releases/latest/download/cdl-exam-prep.apk)
- **リリース一覧・SHA-256 チェックサム**: [Releases ページ](https://github.com/kenken123454321/cdl-exam-prep-android/releases/latest)

### Android 実機へのインストール手順（Android 8.0 / API 26 以上）
1. 上の **Download APK**（または直接ダウンロードリンク）から `cdl-exam-prep.apk` を Android 端末へダウンロードします。
2. ダウンロードした APK ファイルをタップしてインストールを開始します。
3. 「この提供元からのアプリを許可」などの確認が出た場合は、ブラウザまたはファイル管理アプリのインストール権限を一時的に許可して完了します。

> **補足**: 配布している `cdl-exam-prep.apk` はデバッグ署名済みのため、そのまま実機へインストール可能です（完全オフライン動作）。Google Play 等へ公開する場合は、ご自身のキーストアで Release ビルド（R8最適化済み）に署名してください。

---

## アーキテクチャ

単方向データフロー（UDF）に基づく MVVM + Repository 構成です。すべての教材・問題データは APK 内 JSON アセットから読み込み、学習履歴・設定・中断セッションは `DataStore Preferences` で端末ローカルに永続化します。

```mermaid
flowchart TD
    subgraph UI["UI Layer (Jetpack Compose / Material 3)"]
        Shell["CdlAppShell (Navigation Compose)"]
        Home["HomeScreen"]
        Study["StudyHub / Lesson / ServiceMatrix / Flashcard / Glossary"]
        Quiz["QuizHub / QuestionBrowser / QuizSession / QuizResult"]
        Stats["StatsScreen (Radar / Bar / Trend Canvas Charts)"]
    end

    subgraph VM["Presentation Layer (ViewModel + StateFlow)"]
        HVM["HomeViewModel"]
        SVM["StudyViewModel"]
        QVM["QuizViewModel"]
        STVM["StatsViewModel"]
    end

    subgraph Domain["Domain & Repository Layer"]
        Repo["CdlRepository"]
        Analytics["ExamAnalytics (Readiness / SRS / Shuffle / Activity)"]
        Loader["AssetContentLoader (kotlinx.serialization)"]
    end

    subgraph Data["Local Persistence & Offline Assets"]
        Store["ProgressStorage (DataStore Preferences)"]
        Sections["section_1.json .. section_6.json"]
        Matrix["service_matrix.json"]
    end

    Shell --> Home
    Shell --> Study
    Shell --> Quiz
    Shell --> Stats
    Home --> HVM
    Study --> SVM
    Quiz --> QVM
    Stats --> STVM
    HVM --> Repo
    SVM --> Repo
    QVM --> Repo
    STVM --> Repo
    Repo --> Analytics
    Repo --> Store
    Loader --> Sections
    Loader --> Matrix
    Loader --> Repo
```

---

## 収録コンテンツ（全6分野 + 選び分けチートシート）

| 分野 | テーマ | 配点目安 | 本番模試配分 | レッスン | 暗記カード | 演習問題（単一 / 複数） |
| :---: | --- | :---: | :---: | :---: | :---: | :---: |
| **S1** | Google Cloud によるデジタル トランスフォーメーション | 18% | 9問 | 3 | 16 | 30（単一24 / 複数6） |
| **S2** | Google Cloud によるデータ トランスフォーメーションの探求 | 18% | 9問 | 3 | 16 | 30（単一24 / 複数6） |
| **S3** | Google Cloud の AI を活用したイノベーション | 18% | 9問 | 3 | 16 | 30（単一24 / 複数6） |
| **S4** | Google Cloud によるインフラとアプリのモダナイゼーション | 18% | 9問 | 3 | 16 | 30（単一24 / 複数6） |
| **S5** | Google Cloud で実現する信頼とセキュリティ | 18% | 9問 | 3 | 16 | 30（単一24 / 複数6） |
| **S6** | Google Cloud 運用でのスケーリング | 10% | 5問 | 3 | 16 | 30（単一24 / 複数6） |
| **合計** | **全6分野（全問に選択肢ごとの詳細解説付き）** | **100%** | **50問** | **18** | **96** | **180（単一144 / 複数36）** |

加えて、`service_matrix.json` に **6カテゴリ（M1〜M6 / 計47判断ルール）の製品選び分けチートシート** を収録しています。

| ID | 関連分野 | カテゴリ | 判断ルール数 |
| :---: | :---: | --- | :---: |
| **M1** | S2 | データベース＆ストレージ選び分け | 8 |
| **M2** | S4 | コンピュート・アプリ実行＆移行戦略 | 8 |
| **M3** | S3 | AI・ML・生成AI＆エージェント選び分け | 8 |
| **M4** | S2 | データ分析・BI＆ストリーミング基盤 | 7 |
| **M5** | S5 | セキュリティ・ネットワーク＆AI防御 | 8 |
| **M6** | S6 | 運用・オブザーバビリティ・SRE＆コスト管理 | 8 |

---

## 主な機能

### ホーム
- 配点加重の **合格準備度スコア**（0〜100%）とステータス判定（`合格圏内！` / `あと一歩` / `基礎固め中`）
- **試験日カウントダウンピル**（プリセット `7日後` / `14日後` / `30日後` / `60日後` / `クリア`）
- **中断した模擬試験・演習の再開バナー**（解答済数・残り時間・`続きから再開` / `破棄`）
- **今日の学習目標プログレスバー**（`今日の目標: X / Y 問`、達成時はチェックマーク＆バッジ表示）
- 連続学習日数・解答済み問題数・読了レッスン数の KPI 表示と、弱点分野の自動おすすめバナー
- クイックアクション 2×2（今日の10問・本番模擬試験・苦手問題復習・**要復習枚数バッジ付き暗記カード**）

### 学ぶ
- 分野別の体系レッスン（要点・比較表・試験Tips・関連用語・読了管理）
- クイズ画面から関連レッスンを参照した際は `fromQuiz=true` で安全なプレビュー導線を維持（セッションの二重スタックを防止）
- **製品選び分けチートシート（Service Matrix）**: 6カテゴリ比較表・シナリオ別推奨サービス・ひっかけ注意点
- **暗記カード（Leitner 分散学習）**: 3段階評価（`もう一度` / `あやしい` / `完璧！`）による次回出題日スケジューリング
- **重要用語集**: キーワード検索・分野フィルター

### 演習・模試
- **本番模擬試験**（50問 / 90分・配点比どおり出題・未解答優先・一括採点）
- **ハーフ模試**（25問 / 45分）
- **クイック10問**（全分野バランス出題・即時解説）
- **分野別演習 / 未解答集中演習 / 苦手克服 / ブックマーク復習 / 間違い解き直し**
- **問題ブラウザ＆カスタム演習**: 条件絞り込みで任意の演習セットを生成して即開始
- 選択肢シャッフル設定（一問一答・ドリルで毎回順序をランダム化）
- 解答スナップショット保存により、完了後の履歴から全問の解説レビューをいつでも再開可能

### 分析・設定
- **3種類の Canvas グラフ**（外部グラフライブラリ不要・ライト／ダーク両対応）
  1. **分野別バランス（6軸レーダーチャート）**: 合格目安70%破線付き
  2. **直近7日間の演習数（棒グラフ）**: 1日目標ライン付き
  3. **模試スコア推移（折れ線・エリアチャート）**: 合格基準70%破線付き
- 分野別の正答率・カバー率内訳（ダークモードで低コントラストにならない統一配色）
- **クリック可能な模試・演習履歴**: スナップショット付き履歴をタップして `QuizResultScreen` で詳細振り返り
- **学習・表示設定**: 表示テーマ（システム連動 / ライト / ダーク）、1日の目標問題数（10 / 15 / 20 / 30問）、目標試験日、選択肢シャッフル ON/OFF、確認ダイアログ付きデータリセット（テーマ保持）

---

## フォルダ構成

```text
cdl-exam-prep-android/
├── .github/workflows/
│   └── android-ci.yml                     # GitHub Actions (JDK 21 / Test / Lint / Debug & Release)
├── app/
│   ├── build.gradle.kts                   # SDK 36, Compose BOM 2025.05.00, R8 Release 設定
│   ├── proguard-rules.pro                 # kotlinx.serialization / DataStore / Compose 最適化ルール
│   └── src/
│       ├── main/
│       │   ├── assets/content/
│       │   │   ├── section_1.json .. section_6.json
│       │   │   └── service_matrix.json
│       │   ├── java/com/cdlmaster/app/
│       │   │   ├── CdlApplication.kt
│       │   │   ├── MainActivity.kt
│       │   │   ├── data/
│       │   │   │   ├── loader/            # AssetContentLoader
│       │   │   │   ├── model/             # ContentModels, ProgressModels, QuizMode
│       │   │   │   ├── repository/        # CdlRepository, ExamAnalytics
│       │   │   │   └── store/             # ProgressStorage (DataStore / InMemory)
│       │   │   └── ui/
│       │   │       ├── components/        # CommonComponents, ChartComponents
│       │   │       ├── home/              # HomeScreen, HomeViewModel
│       │   │       ├── navigation/        # Screen, CdlAppShell
│       │   │       ├── quiz/              # QuizHub, QuestionBrowser, QuizSession, QuizResult
│       │   │       ├── stats/             # StatsScreen, StatsViewModel
│       │   │       ├── study/             # StudyHub, LessonDetail, ServiceMatrix, Flashcard, Glossary
│       │   │       └── theme/             # Color (readableAccentColor), Type, Theme
│       │   └── res/                       # strings, colors, themes, adaptive launcher icons
│       └── test/java/com/cdlmaster/app/   # ContentIntegrity / ExamAnalytics / ViewModel / Compose テスト
└── README.md
```

---

## ビルド・テスト・Lint・CI・インストール

### ローカル開発コマンド

```bash
# 単体テスト実行（Robolectric / Coroutines / Compose UI Test）
./gradlew testDebugUnitTest --no-daemon

# Android Lint チェック
./gradlew lintDebug --no-daemon

# デバッグ APK ビルド
./gradlew assembleDebug --no-daemon

# リリース APK ビルド（R8 minify + shrinkResources）
./gradlew assembleRelease --no-daemon

# 一括検証（CI と同一）
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease --no-daemon
```

### 実機・エミュレータへのインストール

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### GitHub Actions CI

`.github/workflows/android-ci.yml` により、`main` ブランチへのプッシュおよびプルリクエストごとに JDK 21 環境で以下を自動実行します。

- `./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease --no-daemon`
- `app-debug.apk` のアーティファクトアップロード
- `lint-results-debug.html` のアーティファクトアップロード
