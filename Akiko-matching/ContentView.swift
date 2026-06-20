//
//  ContentView.swift
//  Akiko-matching
//

import SwiftUI
import FirebaseAuth

struct ContentView: View {
    @Environment(AppStore.self) private var store
    @State private var isAuthenticated = false
    @State private var isEmailVerified = false

    var body: some View {
        Group {
            if isAuthenticated {
                if isEmailVerified {
                    if store.hasCompletedOnboarding {
                        MainTabView()
                    } else {
                        OnboardingView()
                    }
                } else {
                    EmailVerificationView(isEmailVerified: $isEmailVerified)
                }
            } else {
                AuthView()
            }
        }
        .animation(.easeInOut(duration: 0.3), value: isAuthenticated)
        .animation(.easeInOut(duration: 0.3), value: isEmailVerified)
        .animation(.easeInOut(duration: 0.3), value: store.hasCompletedOnboarding)
        .onAppear {
            _ = Auth.auth().addStateDidChangeListener { _, user in
                self.isAuthenticated = user != nil
                self.isEmailVerified = user?.isEmailVerified ?? false
                
                if let user, user.isEmailVerified {
                    user.getIDTokenForcingRefresh(true) { _, _ in
                        store.setupFirestore()
                    }
                }
            }
        }
    }
}

#Preview {
    ContentView()
        .environment(AppStore())
}
