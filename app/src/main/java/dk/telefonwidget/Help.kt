package dk.telefonwidget

/** Vejledningen vises i appen (knappen VEJLEDNING). */
object Help {
    val sections: List<Pair<String, String>> = listOf(
        "Hvad kan appen?" to
            "Telefonstyring giver dig widgets med store knapper på hjemmeskærmen, så du kan styre telefonen med stemmen eller med ét tryk. " +
            "Du kan blandt andet sende en SMS med stemmen, optage og sende en lydbesked, ringe op, åbne Gemini og andre apps, tænde lommelygten, sætte en timer, navigere og søge på nettet.\n\n" +
            "Hver widget kan have 1 til 10 knapper. Du vælger selv funktion, tekst og farve på hver knap.",

        "1. Installér appen" to
            "1. Åbn download-linket i Chrome på din Android-telefon.\n" +
            "2. Tryk Hent, og tryk på Åbn, når filen er hentet. Du kan også finde den i appen Filer under Overførsler.\n" +
            "3. Hvis telefonen siger, at installation ikke er tilladt, så tryk Indstillinger, og slå Tillad fra denne kilde til for Chrome. Gå tilbage og tryk Installer.\n" +
            "4. Senere opdateringer kan installeres oven på denne uden at afinstallere først.",

        "2. Giv tilladelser" to
            "Åbn appen, og tryk på GIV TILLADELSER. Svar Tillad til mikrofon, kontakter, SMS og opkald. Du kan også vente, så spørger appen, første gang du bruger en funktion.\n\n" +
            "Hvis telefonen ikke lader dig give tilladelse til SMS (nyere Android-versioner kan blokere det for apps, der ikke er hentet i Play Butik): " +
            "gå til telefonens Indstillinger, Apps, Telefonstyring. Tryk på de tre prikker øverst til højre, og vælg Tillad begrænsede indstillinger. Prøv derefter igen.\n\n" +
            "Uden SMS-tilladelse åbner appen i stedet din beskeder-app med modtager og tekst udfyldt, og du trykker selv på send.",

        "3. Tilføj en widget" to
            "1. Hold fingeren på en tom plads på hjemmeskærmen.\n" +
            "2. Tryk på Widgets.\n" +
            "3. Find Telefonstyring, og træk widgetten ud på skærmen.\n" +
            "4. Der åbner en indstillingsside. Vælg antal knapper (1 til 10). For hver knap vælger du funktion, tekst og farve. Tryk til sidst GEM.\n\n" +
            "Vil du ændre en widget bagefter, så hold fingeren på den og vælg Indstillinger. Kan du ikke finde den mulighed, så fjern widgetten og tilføj en ny.\n\n" +
            "Du kan lave flere widgets, og du kan nøjes med kun én knap, fx kun mikrofonen.",

        "4. Fri tale med mikrofonen (🎤)" to
            "Lav en knap med funktionen Mikrofon. Tryk på den, og sig din kommando på dansk. Eksempler:\n\n" +
            "• Send en SMS til Mette med teksten jeg er på vej\n" +
            "• Send en besked til Peter (så spørger appen, hvad der skal stå)\n" +
            "• Optag en lydbesked til Mette\n" +
            "• Ring til Mette\n" +
            "• Åbn Gemini\n" +
            "• Spørg Gemini om vejret i morgen\n" +
            "• Åbn kamera, åbn Facebook\n" +
            "• Tænd lommelygten, sluk lommelygten\n" +
            "• Timer på 10 minutter\n" +
            "• Navigér til Rådhuspladsen\n" +
            "• Søg efter opskrift på boller\n\n" +
            "Appen bruger Googles talegenkendelse, så Google-appen skal være installeret, og det kan kræve internet.",

        "5. SMS" to
            "Når appen har forstået modtager og tekst, viser den dem i et stort felt, og læser dem højt, hvis TalkBack er slået fra. " +
            "Du vælger SEND, SIG TEKSTEN IGEN eller ANNULLER. Der sendes først, når du trykker SEND.\n\n" +
            "Navnet slås op i dine kontakter. Hvis flere passer, får du en liste at vælge fra.",

        "6. Lydbesked" to
            "1. Tryk på OPTAG, og tal. Tryk på STOP, når du er færdig.\n" +
            "2. Tryk på LYT IGENNEM for at høre optagelsen. Du kan optage igen, så mange gange du vil.\n" +
            "3. Tryk på GODKEND OG SEND. Telefonens delemenu åbner, og du vælger, hvilken app der skal sende den, fx Beskeder eller WhatsApp.\n\n" +
            "Lydfilen sendes først, når du selv vælger app og modtager og trykker send der. Filen slettes fra appen næste gang du optager.",

        "7. Gemini" to
            "• Åbn Gemini åbner Gemini-appen.\n" +
            "• Gemini: stil et spørgsmål med stemmen lader dig sige spørgsmålet og sender det til Gemini. Hvis Gemini ikke kan modtage teksten direkte, kopieres den, så du blot skal indsætte den.\n" +
            "• Gemini-assistent starter telefonens assistent, så du kan tale med Gemini med det samme. Det kræver, at Gemini er valgt som assistent i telefonens indstillinger.",

        "8. Egne talekommandoer" to
            "Tryk på TALEKOMMANDOER i appen. Tryk på TILFØJ, skriv eller sig, hvad du vil sige (fx \"start dagen\"), og vælg, hvad der skal ske. " +
            "Når du bruger mikrofonen, tjekker appen først dine egne sætninger og derefter de almindelige eksempler fra afsnit 4.",

        "9. Hvis noget går galt" to
            "• Forstod ikke: Tal tydeligt, og prøv en af eksempelsætningerne.\n" +
            "• Talegenkendelse mangler: Installér eller opdatér Google-appen.\n" +
            "• Fandt ikke kontakten: Tjek stavemåden, og at kontakten har et telefonnummer.\n" +
            "• SMS sendes ikke: Se afsnit 2 om begrænsede indstillinger.\n" +
            "• Ingen vibration: Brug knappen TEST VIBRATION, og tjek telefonens indstillinger for lyd og vibration.\n\n" +
            "Appen er lavet efter dine ønsker og er ikke fra Google eller telefonens producent."
    )
}
