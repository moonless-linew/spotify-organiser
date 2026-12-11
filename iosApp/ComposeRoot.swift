import OrganiserApp
import SwiftUI

struct ComposeRoot: UIViewControllerRepresentable {
    let graph: AppGraph

    func makeCoordinator() -> SpotifyWebLogin { SpotifyWebLogin(graph: graph) }

    func makeUIViewController(context: Context) -> UIViewController {
        #if targetEnvironment(simulator)
        if ProcessInfo.processInfo.arguments.contains("--demo-review") {
            return ReviewDemoKt.reviewDemoController()
        }
        #endif
        let login = context.coordinator
        let controller = MainViewControllerKt.mainViewController(graph: graph) { login.open($0) }
        login.controller = controller
        return controller
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
