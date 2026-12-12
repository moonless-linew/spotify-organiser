import XCTest

final class ReviewDeckTests: XCTestCase {
    func testDemoSignOutAndSignIn() {
        let app = XCUIApplication()
        app.launchArguments = ["--demo-review", "-AppleLanguages", "(ru)", "-AppleLocale", "ru_RU"]
        app.launch()
        func element(_ label: String) -> XCUIElement {
            app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", label)).firstMatch
        }
        let menu = element("Открыть меню")
        XCTAssertTrue(menu.waitForExistence(timeout: 12))
        menu.tap()
        let signOut = element("Выйти")
        XCTAssertTrue(signOut.waitForExistence(timeout: 5))
        signOut.tap()
        let signIn = element("Войти через Spotify")
        XCTAssertTrue(signIn.waitForExistence(timeout: 5))
        signIn.tap()
        XCTAssertTrue(element("Mood Indigo").waitForExistence(timeout: 5))
    }

    func testSwipeUndoAndStableHistoryWithDifferentTitleLengths() {
        let app = XCUIApplication()
        app.launchArguments = ["--demo-review", "-AppleLanguages", "(ru)", "-AppleLocale", "ru_RU"]
        app.launch()

        func text(_ label: String) -> XCUIElement {
            app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", label)).firstMatch
        }
        let first = text("Mood Indigo")
        XCTAssertTrue(first.waitForExistence(timeout: 12))
        let undo = text("Отменить последний шаг")
        let card = app.coordinate(withNormalizedOffset: CGVector(dx: 0.48, dy: 0.40))
        let right = app.coordinate(withNormalizedOffset: CGVector(dx: 0.85, dy: 0.40))

        card.press(forDuration: 0.05, thenDragTo: right)
        XCTAssertTrue(text("Feeling Good").waitForExistence(timeout: 5))
        XCTAssertTrue(undo.waitForExistence(timeout: 5))
        let buttonY = undo.frame.midY
        card.press(forDuration: 0.05, thenDragTo: right)
        XCTAssertTrue(text("Live at the Village Vanguard — Evening Session").waitForExistence(timeout: 5))
        XCTAssertEqual(undo.frame.midY, buttonY, accuracy: 1)

        card.press(forDuration: 0.05, thenDragTo: right)
        XCTAssertTrue(text("3 / 4").waitForExistence(timeout: 5))
        let oldest = text("Mood Indigo")
        XCTAssertTrue(oldest.exists)
        XCTAssertLessThan(oldest.frame.maxY + 18, app.frame.maxY - 24)
        undo.tap()
        XCTAssertTrue(text("2 / 4").waitForExistence(timeout: 5))
        undo.tap()
        XCTAssertTrue(text("Feeling Good").waitForExistence(timeout: 5))
        XCTAssertTrue(text("1 / 4").exists)
    }

    func testSpanishGestureEditorAndPlaylistPicker() {
        let app = XCUIApplication()
        app.launchArguments = ["--demo-review", "-AppleLanguages", "(es)", "-AppleLocale", "es_ES"]
        app.launch()
        func element(_ label: String) -> XCUIElement {
            app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", label)).firstMatch
        }
        XCTAssertTrue(element("Revisión").waitForExistence(timeout: 12))
        element("Abrir menú").tap()
        element("Deslizamientos").tap()
        app.buttons["gesture-North"].tap()
        XCTAssertTrue(element("Cancelar").waitForExistence(timeout: 4))
        app.buttons["choose-playlist"].tap()
        XCTAssertTrue(element("Elegir una playlist").waitForExistence(timeout: 4))
        let playlist = app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", "Late Night Jazz")).firstMatch
        XCTAssertTrue(playlist.waitForExistence(timeout: 4))
        playlist.tap()
        XCTAssertTrue(app.buttons["gesture-North"].waitForExistence(timeout: 4))
        app.buttons["gesture-North"].tap()
        XCTAssertTrue(app.buttons["choose-playlist"].label.contains("Late Night Jazz"))
    }
}
