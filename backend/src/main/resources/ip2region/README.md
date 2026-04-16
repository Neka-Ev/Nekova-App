# ip2region data file

Place `ip2region.xdb` in this folder for local IP region lookup.

Default lookup order in `IpLocationService`:

1. `app.ip2region.db-path` from `application.yml`
2. classpath: `ip2region/ip2region.xdb`
3. `./ip2region.xdb`
4. `./backend/src/main/resources/ip2region/ip2region.xdb`

When the file is missing, the service keeps DB cached location and will not overwrite it with `unknown`.

