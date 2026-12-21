// SocialBridge — Sign in with Apple + Google on iOS (Created by Andrew Abo Alhana — AA).
// Kotlin hands a SHA-256 of a random nonce; we put it in the provider request and return the ID token, which
// Kotlin exchanges at Supabase (grant_type=id_token) with the raw nonce (Apple only; Google 8 has no nonce). Google shows only when GIDClientID is set.
import Foundation
import UIKit
import AuthenticationServices
import CryptoKit
import GoogleSignIn
import Shared

final class SocialBridge: NSObject, IosSocialHandler, ASAuthorizationControllerDelegate, ASAuthorizationControllerPresentationContextProviding {
    private var appleCallback: IosSocialCallback?

    func isAvailable(provider: String) -> Bool {
        switch provider {
        case "apple": return true
        case "google":
            let id = Bundle.main.object(forInfoDictionaryKey: "GIDClientID") as? String ?? ""
            return id.hasSuffix(".apps.googleusercontent.com")
        default: return false
        }
    }

    func sha256Hex(text: String) -> String {
        SHA256.hash(data: Data(text.utf8)).map { String(format: "%02x", $0) }.joined()
    }

    func signIn(provider: String, hashedNonce: String, callback: IosSocialCallback) {
        DispatchQueue.main.async {
            if provider == "apple" { self.apple(hashedNonce, callback) } else { self.google(hashedNonce, callback) }
        }
    }

    // MARK: Apple
    private func apple(_ hashedNonce: String, _ callback: IosSocialCallback) {
        let request = ASAuthorizationAppleIDProvider().createRequest()
        request.requestedScopes = [.fullName, .email]
        request.nonce = hashedNonce
        appleCallback = callback
        let controller = ASAuthorizationController(authorizationRequests: [request])
        controller.delegate = self
        controller.presentationContextProvider = self
        controller.performRequests()
    }

    func authorizationController(controller: ASAuthorizationController, didCompleteWithAuthorization authorization: ASAuthorization) {
        let cb = appleCallback; appleCallback = nil
        guard let cred = authorization.credential as? ASAuthorizationAppleIDCredential,
              let data = cred.identityToken, let token = String(data: data, encoding: .utf8) else {
            cb?.onResult(idToken: nil, name: nil, error: "no_token"); return
        }
        // Apple sends the name only the first time the user signs in.
        let name = [cred.fullName?.givenName, cred.fullName?.familyName].compactMap { $0 }.joined(separator: " ")
        cb?.onResult(idToken: token, name: name.isEmpty ? nil : name, error: nil)
    }

    func authorizationController(controller: ASAuthorizationController, didCompleteWithError error: Error) {
        let cb = appleCallback; appleCallback = nil
        let cancelled = (error as? ASAuthorizationError)?.code == .canceled
        cb?.onResult(idToken: nil, name: nil, error: cancelled ? "cancelled" : "apple_failed")
    }

    func presentationAnchor(for controller: ASAuthorizationController) -> ASPresentationAnchor {
        Self.keyWindow() ?? ASPresentationAnchor()
    }

    // MARK: Google
    private func google(_ hashedNonce: String, _ callback: IosSocialCallback) {
        guard let root = Self.topController() else { callback.onResult(idToken: nil, name: nil, error: "no_window"); return }
        // GoogleSignIn 8 has no nonce parameter: the token carries none, and Kotlin sends no nonce to Supabase for Google.
        GIDSignIn.sharedInstance.signIn(withPresenting: root, hint: nil, additionalScopes: nil) { result, error in
            if let error = error as NSError? {
                let cancelled = error.domain == kGIDSignInErrorDomain && error.code == GIDSignInError.canceled.rawValue
                callback.onResult(idToken: nil, name: nil, error: cancelled ? "cancelled" : "google_failed")
                return
            }
            guard let user = result?.user, let token = user.idToken?.tokenString else {
                callback.onResult(idToken: nil, name: nil, error: "no_token"); return
            }
            callback.onResult(idToken: token, name: user.profile?.name, error: nil)
        }
    }

    // MARK: Windows
    private static func keyWindow() -> UIWindow? {
        UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.flatMap { $0.windows }.first { $0.isKeyWindow }
    }

    private static func topController() -> UIViewController? {
        var top = keyWindow()?.rootViewController
        while let next = top?.presentedViewController { top = next }
        return top
    }
}
