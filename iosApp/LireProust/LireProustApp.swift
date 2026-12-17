import SwiftUI
import LireProustShared

/// Application iOS : l'interface est celle du module partagé (Compose Multiplatform), la même
/// que sur Android. Voir docs/decisions/0009-plan-ios-ipad.md.
@main
struct LireProustApp: App {
    var body: some Scene {
        WindowGroup {
            ReaderView()
                .ignoresSafeArea()
        }
    }
}

struct ReaderView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
