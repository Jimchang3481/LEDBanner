<p align="center">
  <img width="160" src="screenshots/appicon/appicon.png" alt="LED Banner Logo">
</p>

<h1 align="center">LED Banner 跑馬燈</h1>

<p align="center">
  一款基於 Android 平台、以 Kotlin 與 Jetpack Compose 開發的純淨跑馬燈應用程式。<br>
  採用 Material 3 介面設計與零重組高幀率渲染架構，提供完整的文字排版、特效、背景裁切、手繪裝飾與本機收藏備份功能，全程無廣告且不依賴網路連線。
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-10%2B%20(API%2029)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 10+">
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
</p>

---

## 📱 主要功能

* **✍️ 文字排版與字體擴充**：支援連續字級與字距調整、自訂快捷表情符號列，內建黑體、Google Sans、明體與等寬體，並可匯入本機 `.ttf` / `.otf` 字體檔案。
* **🎨 外觀特效與手繪美化**：提供霓虹燈效、文字描邊、無縫彩虹漸層、圓形／方形點陣濾鏡，以及內建畫筆、螢光筆、橡皮擦與圈選刪除的手繪塗鴉畫布。
* **🖼️ 背景自訂與流動光條**：支援純色、漸層、平滑呼吸閃爍與本機圖片背景，可自由雙指縮放與拖曳裁切顯示區域並調整遮罩暗度；流動光條可自動貼合預覽框與手機螢幕實體圓角。
* **⚡ 動態播放與防誤觸控制**：支援由右至左、由左至右、來回彈跳與靜止置中四種模式、平滑文字呼吸閃爍與鏡像翻轉；全螢幕模式支援保持螢幕恆亮、自動最大亮度、多種防誤觸退出手勢與懸浮快捷控制列。
* **📚 收藏管理與 JSON 備份**：內建多語系精選範本，收藏卡片支援螢幕等比例預覽收折、一鍵直接全螢幕播放、釘選置頂、搜尋與長按拖曳排序；設定與收藏可匯出及匯入為 JSON 檔案，並同步內嵌自訂背景圖片。
* **🌐 多語言與介面設計**：支援繁體中文、简体中文、English、日本語、한국어 與跟隨系統即時切換；介面採懸浮導航列、全螢幕 Edge-to-Edge 上下漸層過渡、AMOLED 純黑色主題、系統動態配色、預測返回手勢與 Android 13+ 主題化單色圖示。

---

## 🛠️ 技術棧與系統需求

* **開發語言**：![Kotlin](https://img.shields.io/badge/kotlin-%237F52FF.svg?style=for-the-badge&logo=kotlin&logoColor=white)
* **UI 框架**：![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white) (Material 3)
* **版本控制**：![Git](https://img.shields.io/badge/git-%23F05033.svg?style=for-the-badge&logo=git&logoColor=white) ![GitHub](https://img.shields.io/badge/github-%23121011.svg?style=for-the-badge&logo=github&logoColor=white)
* **系統版本**：Android 10（API 29）或以上（`compileSdk 37` / `targetSdk 37`）
* **隱私與權限**：本專案未宣告網路權限，所有設定、自訂字體、圖片與收藏資料皆於裝置本機處理與儲存。

---

## 📸 介面截圖與功能展示

| 跑馬燈內容設定 | 跑馬燈外觀設定 | 收藏與範本 | App 設定 |
| :---: | :---: | :---: | :---: |
| ![內容設定](screenshots/feature_marquee_1.png) | ![外觀設定](screenshots/feature_marquee_2.png) | ![收藏與範本](screenshots/function_save_preset.png) | ![App 設定](screenshots/page_app_settings.png) |

---

## 🤖 開發方式與實作說明

本專案於開發過程中採用 **AI 輔助開發**：

核心架構、功能規劃與實機測試由開發者主導，程式碼撰寫與重構部分由 Gemini 協作完成。

[**Read English Version**](README_EN.md)
