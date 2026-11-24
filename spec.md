# Kryteria akceptacji

| Identyfikator | Scenariusz | G (Given) | W (When) | T (Then) |
|---|---|---|---|---|
| AC-01 | Pobranie listy rezerwacji | w systemie są zapisane rezerwacje | klient wysyła żądanie `GET /reservations` | system zwraca `200 OK` i listę rezerwacji |
| AC-02 | Pobranie rezerwacji po ID | istnieje rezerwacja o podanym ID | klient wysyła żądanie `GET /reservations/{id}` | system zwraca `200 OK` i rezerwację o tym ID; dla nieistniejącego ID zwraca `404 Not Found` |
| AC-03 | Utworzenie rezerwacji | sala istnieje, a początek terminu jest w przyszłości i poprzedza koniec | klient wysyła żądanie `POST /reservations/reserve/{spaceId}` z datami rezerwacji | system zwraca `200 OK`, zapisuje rezerwację i zwraca jej ID oraz dane terminu |
| AC-04 | Odrzucenie niepoprawnego terminu | początek rezerwacji jest w przeszłości albo koniec nie następuje po początku | klient wysyła żądanie utworzenia rezerwacji | system zwraca `400 Bad Request` i nie zapisuje rezerwacji |
| AC-05 | Aktualizacja rezerwacji | istnieje rezerwacja o podanym ID, a nowe daty są poprawne | klient wysyła żądanie `PUT /reservations/{id}` z nowymi datami | system zwraca `200 OK` i aktualizuje daty wskazanej rezerwacji |
| AC-06 | Usunięcie rezerwacji | istnieje rezerwacja o podanym ID | klient wysyła żądanie `DELETE /reservations/{id}`, a następnie pobiera ją po ID | system zwraca `200 OK` przy usuwaniu, a późniejsze pobranie zwraca `404 Not Found` |
