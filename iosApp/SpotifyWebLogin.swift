import AuthenticationServices
import OrganiserApp
import UIKit

final class SpotifyWebLogin: NSObject, ASWebAuthenticationPresentationContextProviding {
    private let graph: AppGraph
    private var session: ASWebAuthenticationSession?
    weak var controller: UIViewController?

    init(graph: AppGraph) { self.graph = graph }

    func open(_ address: String) {
        guard let url = URL(string: address), controller?.view.window != nil else {
            graph.spotifyBrowserClosed()
            return
        }
        let login = ASWebAuthenticationSession(url: url, callbackURLScheme: "ru.linew.spotify.organiser.auth") {
            [weak self] callback, _ in
            DispatchQueue.main.async {
                guard let self else { return }
                self.session = nil
                if let callback {
                    self.graph.finishSpotifyLogin(callback: callback.absoluteString)
                } else {
                    self.graph.spotifyBrowserClosed()
                }
            }
        }
        login.presentationContextProvider = self
        session = login
        if !login.start() {
            session = nil
            graph.spotifyBrowserClosed()
        }
    }

    func presentationAnchor(for session: ASWebAuthenticationSession) -> ASPresentationAnchor {
        controller?.view.window ?? ASPresentationAnchor()
    }
}
