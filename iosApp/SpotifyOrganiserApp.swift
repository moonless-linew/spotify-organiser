import OrganiserApp
import SwiftUI

@main
struct SpotifyOrganiserApp: App {
    private let graph = AppGraph(
        onboardingCompleted: UserDefaults.standard.bool(forKey: "onboarding.completed"),
        secureStorage: KeychainSessionStorage(),
        readReviewSettings: { UserDefaults.standard.string(forKey: "review.settings.v1") },
        saveReviewSettings: { UserDefaults.standard.set($0, forKey: "review.settings.v1") },
        history: IosHistory.shared.create(
            read: { UserDefaults.standard.string(forKey: "review.history." + $0) },
            save: { UserDefaults.standard.set($1, forKey: "review.history." + $0) }
        ),
        saveOnboardingCompletion: { UserDefaults.standard.set(true, forKey: "onboarding.completed") }
    )

    var body: some Scene {
        WindowGroup {
            ComposeRoot(graph: graph).ignoresSafeArea()
        }
    }
}
