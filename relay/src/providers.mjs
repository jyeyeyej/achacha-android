const SEOUL = "http://ws.bus.go.kr/api/rest";
const GYEONGGI = "https://apis.data.go.kr/6410000";

function xmlDecode(value = "") {
  return value.replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1").replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&amp;/g, "&");
}

export function tag(xml, name) {
  return xmlDecode(xml.match(new RegExp(`<${name}>([\\s\\S]*?)</${name}>`, "i"))?.[1]?.trim() ?? "");
}

export function xmlItems(xml, name = "itemList") {
  return [...xml.matchAll(new RegExp(`<${name}>([\\s\\S]*?)</${name}>`, "gi"))].map((match) => match[1]);
}

function numberOrNull(value) {
  const parsed = Number(value);
  return Number.isFinite(parsed) && value !== "" ? parsed : null;
}

function asArray(value) {
  if (!value) return [];
  return Array.isArray(value) ? value : [value];
}

async function requestText(baseUrl, params, serviceKey, fetchImpl) {
  const url = new URL(baseUrl);
  url.searchParams.set("serviceKey", serviceKey);
  for (const [name, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== "") url.searchParams.set(name, String(value));
  }
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 12_000);
  try {
    const response = await fetchImpl(url, { signal: controller.signal, headers: { Accept: "application/json, application/xml" } });
    const text = await response.text();
    if (!response.ok) throw new Error(`UPSTREAM_HTTP_${response.status}`);
    return text;
  } finally {
    clearTimeout(timeout);
  }
}

function assertSeoul(xml) {
  if (tag(xml, "headerCd") !== "0") throw new Error(`UPSTREAM_${tag(xml, "headerCd") || "INVALID"}`);
}

function parseGyeonggi(text) {
  const response = JSON.parse(text).response;
  if (Number(response?.msgHeader?.resultCode) !== 0) throw new Error(`UPSTREAM_${response?.msgHeader?.resultCode ?? "INVALID"}`);
  return response;
}

export function createProviders(serviceKey, fetchImpl = fetch) {
  return {
    async searchStops(region, query) {
      if (region === "SEOUL") {
        const xml = await requestText(`${SEOUL}/stationinfo/getStationByName`, { stSrch: query }, serviceKey, fetchImpl);
        assertSeoul(xml);
        return xmlItems(xml).map((item) => ({
          provider: "SEOUL",
          id: tag(item, "stId"),
          publicNumber: tag(item, "arsId") || null,
          name: tag(item, "stNm"),
          direction: tag(item, "nxtStn") || null,
          latitude: numberOrNull(tag(item, "tmY") || tag(item, "posY")),
          longitude: numberOrNull(tag(item, "tmX") || tag(item, "posX")),
        })).filter((stop) => stop.id && stop.name);
      }
      const text = await requestText(`${GYEONGGI}/busstationservice/v2/getBusStationListv2`, { keyword: query, format: "json" }, serviceKey, fetchImpl);
      const response = parseGyeonggi(text);
      return asArray(response.msgBody?.busStationList).map((item) => ({
        provider: "GYEONGGI",
        id: String(item.stationId),
        publicNumber: item.mobileNo ? String(item.mobileNo) : null,
        name: String(item.stationName),
        direction: item.regionName ? String(item.regionName) : null,
        latitude: numberOrNull(item.y),
        longitude: numberOrNull(item.x),
      }));
    },

    async routes(region, stopId, publicNumber) {
      if (region === "SEOUL") {
        const xml = await requestText(`${SEOUL}/stationinfo/getStationByUid`, { arsId: publicNumber }, serviceKey, fetchImpl);
        assertSeoul(xml);
        const unique = new Map();
        for (const item of xmlItems(xml)) {
          const route = {
            provider: "SEOUL",
            id: tag(item, "busRouteId"),
            number: tag(item, "rtNm") || tag(item, "busRouteAbrv"),
            direction: tag(item, "adirection") || null,
            stopOrder: numberOrNull(tag(item, "staOrd")),
          };
          if (route.id && route.number) unique.set(`${route.id}:${route.stopOrder}`, route);
        }
        return [...unique.values()];
      }
      const text = await requestText(`${GYEONGGI}/busstationservice/v2/getBusStationViaRouteListv2`, { stationId: stopId, format: "json" }, serviceKey, fetchImpl);
      const response = parseGyeonggi(text);
      return asArray(response.msgBody?.busRouteList).map((item) => ({
        provider: "GYEONGGI",
        id: String(item.routeId),
        number: String(item.routeName),
        direction: item.routeDestName ? String(item.routeDestName) : null,
        stopOrder: numberOrNull(item.staOrder),
      }));
    },

    async arrivals(region, stopId, routeId, stopOrder) {
      let first;
      let second;
      let observedAt = null;
      if (region === "SEOUL") {
        const xml = await requestText(`${SEOUL}/arrive/getArrInfoByRoute`, { stId: stopId, busRouteId: routeId, ord: stopOrder }, serviceKey, fetchImpl);
        assertSeoul(xml);
        const item = xmlItems(xml)[0];
        if (item) {
          first = { vehicleId: tag(item, "vehId1") || null, etaSeconds: numberOrNull(tag(item, "traTime1")), remainingStops: numberOrNull(tag(item, "sectOrd1")), message: tag(item, "arrmsg1") || null };
          second = { vehicleId: tag(item, "vehId2") || null, etaSeconds: numberOrNull(tag(item, "traTime2")), remainingStops: numberOrNull(tag(item, "sectOrd2")), message: tag(item, "arrmsg2") || null };
        }
      } else {
        const text = await requestText(`${GYEONGGI}/busarrivalservice/v2/getBusArrivalItemv2`, { stationId: stopId, routeId, staOrder: stopOrder, format: "json" }, serviceKey, fetchImpl);
        const response = parseGyeonggi(text);
        const item = asArray(response.msgBody?.busArrivalItem)[0];
        observedAt = response.msgHeader?.queryTime ?? null;
        if (item) {
          first = { vehicleId: item.vehId1 ? String(item.vehId1) : null, etaSeconds: numberOrNull(item.predictTimeSec1) ?? (numberOrNull(item.predictTime1) == null ? null : Number(item.predictTime1) * 60), remainingStops: numberOrNull(item.locationNo1), message: item.flag ? String(item.flag) : null };
          second = { vehicleId: item.vehId2 ? String(item.vehId2) : null, etaSeconds: numberOrNull(item.predictTimeSec2) ?? (numberOrNull(item.predictTime2) == null ? null : Number(item.predictTime2) * 60), remainingStops: numberOrNull(item.locationNo2), message: null };
        }
      }
      const available = (first?.etaSeconds ?? 0) > 0;
      return {
        provider: region,
        first: available ? first : null,
        second: (second?.etaSeconds ?? 0) > 0 ? second : null,
        observedAt,
        fetchedAt: new Date().toISOString(),
        status: available ? ((second?.etaSeconds ?? 0) > 0 ? "AVAILABLE" : "PARTIAL") : "NO_SERVICE",
      };
    },
  };
}
