import SwiftUI
import MapKit
struct TestView: View {
    @State private var position: Int = 0
    var body: some View { Text("Hello") }
    func performSearch() {
        let search = MKLocalSearch(request: MKLocalSearch.Request())
        search.start { response, error in
            position = 1
        }
    }
}
