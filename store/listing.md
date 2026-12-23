# Google Play listing

## App name (30 characters at most)

Next Tram: Luas times

## Short description (80 at most)

See when the next Luas is due, right on your watch face. Unofficial.

## Full description

When's the next tram? Look at your watch.

This is an unofficial app. It doesn't represent a government entity, and isn't connected to Luas or Transport Infrastructure Ireland (TII).

Next Tram shows live Luas times on your Wear OS watch:

• On the watch face: a complication that counts down to the next tram, then moves on to the one after.
• On a tile: the next three trams from your stop, and any disruption on the line.
• In the app: opens on your nearest stop, with both directions.

Add the stops you use as favourites and say when you use them. In the morning, your watch shows trams to work. In the afternoon, trams home.

Every stop on the Red and Green Lines is included. There's no phone app to install, no account and no ads.

WHERE THE INFORMATION COMES FROM
The times, stops and disruption notices come from TII's Luas Forecasting API, published on Ireland's open data portal under the Creative Commons Attribution 4.0 licence:
https://data.gov.ie/dataset/luas-forecasting-api
TII's website: https://www.tii.ie/
The times are forecasts, and can differ from the displays at the stops.

The tram icon is Google's Material Symbols "tram", under the Apache License 2.0.

(Google Play rejected 1.0.3 in December 2026 for having no link to the official source here. Apps that show government information need the link and the disclaimer.)

## Graphics

- `icon-512.png`, `feature-graphic.png`: drawn by `StoreGraphics.java`, from Google's Material Symbols "tram" icon
- `screenshots/`: from the Wear OS 6 emulator, with example times

## Play Console

- **Category:** Maps & Navigation
- **Form factor:** add Wear OS under Advanced settings > Form factors, and upload the bundle to the Wear OS track.
- **Privacy policy:** https://blog.drinkbird.com/next-tram/privacy/, published from the blog repo (`next-tram-privacy.md`). Keep it in step with `PRIVACY.md`.
- **Ads:** none. **Account needed:** no.
- **Location permission:** only while the app is in use. There's no background location to declare.
- **Data safety:** precise location, collected but not shared, processed only for the request and never stored, optional, for app functionality; encrypted in transit; no accounts. The position never leaves the watch, but the nearest stop's code does go to TII's service, and in the city centre it places the user within Google's 3 km² line for precise location. Play shows this as no data collected, because ephemeral processing isn't listed.
