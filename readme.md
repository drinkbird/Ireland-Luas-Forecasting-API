# Next Tram

A Wear OS app that shows when the next Luas tram is due, on the watch face, on a tile and in the app.

<img src="store/screenshots/1-tile.png" width="200" alt="The tile: Dawson, to Broombridge, 4 min, then 11 and 19 min"> <img src="store/screenshots/2-departures.png" width="200" alt="The app: both directions at Dawson"> <img src="store/screenshots/3-branches.png" width="200" alt="Belgard, with trams to Tallaght and Saggart"> <img src="store/screenshots/4-favourites.png" width="200" alt="Favourites for mornings and afternoons">

- **Watch face:** a complication with the wait for the next tram. It counts down, then moves on to the following tram.
- **Tile:** the next three trams, and any disruption on the line.
- **App:** opens on your nearest favourite stop, or the nearest stop when none is close.

A favourite is a stop, a direction and a time of day: for example Phibsborough to Brides Glen in the mornings, and Dawson to Broombridge in the afternoons. The tile and the watch face show the one for now.

It works without a phone app, an account or a server of its own.

## Build

Needs JDK 21 and the Android SDK (platform 37.2).

```
./gradlew testDebugUnitTest assembleDebug
```

Release builds are signed when `keystore.properties` exists: see `app/build.gradle`.

## How it works

- `domain/` has the rules in plain Kotlin: which stop to show, which favourite is for now, how many minutes are left.
- `data/` reads the forecasts and keeps the latest for each stop.
- `ui/`, `tile/` and `complication/` show them.

Forecasts are kept as clock times rather than minutes, so everything counts down between fetches and without a connection.

### The Luas forecasting API

```
GET https://luasforecasts.rpa.ie/xml/get.ashx?action=forecast&stop=PHI&encrypt=false
GET https://luasforecasts.rpa.ie/xml/get.ashx?action=stops&encrypt=false
```

Things to know if you use it yourself:

- `dueMins` is a number, `DUE`, or empty. When it's empty, the `tram` isn't a tram: its destination is a note such as `No trams forecast` or `No Northbound Service`.
- For a stop it doesn't know, it redirects to an HTML error page.
- `action=stops` lists the stops with their coordinates. `app/src/main/res/raw/stops.xml` is a copy: replace it when stops open or change name.

## The old API

Until 2026 this repository was a JSON API over the same data, in F#. It's at the [`fsharp-api`](../../tree/fsharp-api) tag.

## Credits

Unofficial, and not connected to Luas or Transport Infrastructure Ireland. The times come from TII's [Luas Forecasting API](https://data.gov.ie/dataset/luas-forecasting-api), under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).

The tram icon is Google's [Material Symbols](https://github.com/google/material-design-icons) "tram", under the [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).

The code is © Anastasios (Tasos) Piotopoulos, [DrinkBird](http://drinkbird.com), under [CC BY 4.0](LICENSE.txt). If you reuse it, credit "Tasos Piotopoulos, DrinkBird", link to [this repository](https://github.com/drinkbird/Ireland-Luas-Forecasting-API) and the licence, and say if you changed anything.

Developed by Tasos Piotopoulos of [DrinkBird](http://drinkbird.com). [Privacy policy](https://blog.drinkbird.com/next-tram/privacy/).
