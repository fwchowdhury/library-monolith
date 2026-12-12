# Library Checkout (Part 1: Monolith)

One deployable Java 21 application. It uses only the JDK (no Maven or Spring).

## Setup

    javac -d out $(find src -name "*.java")
    java -cp out library.LibraryTests     # runs 14 unit and acceptance tests
    java -cp out library.Main 8080        # starts the server on http://127.0.0.1:8080

## Endpoints

| Method | Path | Parameters | Use case |
| --- | --- | --- | --- |
| GET | /books | q (optional) | UC1 search |
| POST | /books | isbn, title, author, copies | UC5 add book |
| POST | /members | id, name | register member |
| POST | /checkout | memberId, isbn | UC2 check out |
| POST | /holds | memberId, isbn | UC3 place hold |
| POST | /returns | loanId | UC4 and UC6 return and late fee |

## Design patterns

| Pattern | Class(es) | Purpose |
| --- | --- | --- |
| Layered architecture | web (LibraryServer), facade, domain, repository | Keeps HTTP code out of business rules |
| Repository | Repository, InMemoryRepository | Hides storage behind an interface |
| Strategy | LateFeePolicy, PerDayFee | Swap fee rules without changing returns |
| Factory | LoanFactory | Central place for the 14-day loan rule |
| Observer | HoldObserver, HoldNotifier, HoldQueue | Notifies the next member when a book returns |
| Template Method | ReturnProcess, StandardReturnProcess | Fixed return steps; subclasses choose the fee rule |
| Facade | LibraryFacade | One entry point for all use cases |
