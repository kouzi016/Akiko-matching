//
//  Akiko_matchingApp.swift
//  Akiko-matching
//
//  Created by KOJI OSAKI on 2026/05/29.
//

import SwiftUI
import FirebaseCore
import UserNotifications

class AppDelegate: NSObject, UIApplicationDelegate {
    func application(_ application: UIApplication,
                     didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey : Any]? = nil) -> Bool {
        FirebaseApp.configure()
        
        let center = UNUserNotificationCenter.current()
        center.requestAuthorization(options: [.alert, .badge, .sound]) { granted, error in
            if granted {
                print("Notification permission granted.")
            } else if let error = error {
                print("Notification permission error: \(error)")
            }
        }
        center.delegate = self
        
        // クイックリプライ用のアクションとカテゴリを登録
        let replyAction = UNTextInputNotificationAction(
            identifier: "REPLY_ACTION",
            title: "返信する",
            options: [],
            textInputButtonTitle: "送信",
            textInputPlaceholder: "メッセージを入力..."
        )
        
        let chatCategory = UNNotificationCategory(
            identifier: "CHAT_MESSAGE_CATEGORY",
            actions: [replyAction],
            intentIdentifiers: [],
            options: .customDismissAction
        )
        
        center.setNotificationCategories([chatCategory])
        
        return true
    }
}

extension AppDelegate: UNUserNotificationCenterDelegate {
    func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification, withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void) {
        // フォアグラウンドでも通知を表示する
        completionHandler([.banner, .sound])
    }
    
    func userNotificationCenter(_ center: UNUserNotificationCenter, didReceive response: UNNotificationResponse, withCompletionHandler completionHandler: @escaping () -> Void) {
        
        let userInfo = response.notification.request.content.userInfo
        guard let threadIdString = userInfo["threadId"] as? String else {
            completionHandler()
            return
        }
        
        // クイックリプライの場合
        if let textResponse = response as? UNTextInputNotificationResponse,
           response.actionIdentifier == "REPLY_ACTION" {
            let text = textResponse.userText
            if !text.isEmpty {
                NotificationCenter.default.post(name: NSNotification.Name("ReplyChatThread"), object: ["threadId": threadIdString, "text": text])
                completionHandler()
                return
            }
        }
        
        // それ以外（タップして開いた場合など）
        NotificationCenter.default.post(name: NSNotification.Name("OpenChatThread"), object: threadIdString)
        completionHandler()
    }
}

@main
struct Akiko_matchingApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var delegate
    
    @State private var store = AppStore()

    var body: some Scene {
        WindowGroup {
            // エントリーポイントを SignUpView などに変更するか、
            // ContentView 内で認証状態に応じて出し分ける想定
            ContentView()
                .environment(store)
                .preferredColorScheme(store.appAppearance == .dark ? .dark : .light)
        }
    }
}
