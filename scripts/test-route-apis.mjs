import fs from "node:fs";
import path from "node:path";

const root = path.resolve(import.meta.dirname, "..");
const envText = fs.readFileSync(path.join(root, ".env"), "utf8");
const env = Object.fromEntries(
  envText
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter((line) => line && !line.startsWith("#") && line.includes("="))
    .map((line) => {
      const index = line.indexOf("=");
      const key = line.slice(0, index).trim();
      let value = line.slice(index + 1).trim();
      if ((value.startsWith('"') && value.endsWith('"')) || (value.startsWith("'") && value.endsWith("'"))) {
        value = value.slice(1, -1);
      }
      return [key, value];
    }),
);

const rawKey = env.DATA_GO_KR_SERVICE_KEY?.trim();
if (!rawKey) throw new Error("DATA_GO_KR_SERVICE_KEY가 없습니다.");
let serviceKey = rawKey;
try {
  if (/%[0-9a-f]{2}/i.test(rawKey)) serviceKey = decodeURIComponent(rawKey);
} catch {
  // 잘못 인코딩된 값은 원문을 사용한다.
}

function value(xml, tag) {
  return xml.match(new RegExp(`<${tag}>([\\s\\S]*?)</${tag}>`, "i"))?.[1]?.trim();
}

function items(xml, tag) {
  return [...xml.matchAll(new RegExp(`<${tag}>([\\s\\S]*?)</${tag}>`, "gi"))].map((match) => match[1]);
}

async function get(url, params) {
  const target = new URL(url);
  for (const [key, paramValue] of Object.entries(params)) target.searchParams.set(key, paramValue);
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 15_000);
  try {
    const response = await fetch(target, { signal: controller.signal });
    return { status: response.status, text: await response.text() };
  } finally {
    clearTimeout(timeout);
  }
}

async function main() {
  const seoulSearch = await get("http://ws.bus.go.kr/api/rest/stationinfo/getStationByName", {
    serviceKey,
    stSrch: env.SEOUL_TEST_STATION_QUERY?.trim() || "서울역버스환승센터",
  });
  const seoulStop = items(seoulSearch.text, "itemList")
    .map((item) => ({ arsId: value(item, "arsId"), name: value(item, "stNm") }))
    .find((stop) => stop.arsId);
  if (!seoulStop) throw new Error("서울 정류장 검색 결과가 없습니다.");

  const seoulRoutes = await get("http://ws.bus.go.kr/api/rest/stationinfo/getStationByUid", {
    serviceKey,
    arsId: seoulStop.arsId,
  });
  const seoulRouteItems = items(seoulRoutes.text, "itemList");
  if (value(seoulRoutes.text, "headerCd") !== "0" || seoulRouteItems.length === 0) {
    throw new Error("서울 경유 노선 조회에 실패했습니다.");
  }

  const gyeonggiSearch = await get("https://apis.data.go.kr/6410000/busstationservice/v2/getBusStationListv2", {
    serviceKey,
    keyword: env.GYEONGGI_TEST_STATION_QUERY?.trim() || "수원역",
    format: "json",
  });
  const gyeonggiSearchJson = JSON.parse(gyeonggiSearch.text);
  const gyeonggiStops = gyeonggiSearchJson.response?.msgBody?.busStationList ?? [];
  const gyeonggiStop = (Array.isArray(gyeonggiStops) ? gyeonggiStops : [gyeonggiStops]).find((stop) => stop.stationId);
  if (!gyeonggiStop) throw new Error("경기 정류장 검색 결과가 없습니다.");

  const gyeonggiRoutes = await get(
    "https://apis.data.go.kr/6410000/busstationservice/v2/getBusStationViaRouteListv2",
    { serviceKey, stationId: String(gyeonggiStop.stationId), format: "json" },
  );
  const gyeonggiRouteJson = JSON.parse(gyeonggiRoutes.text);
  const gyeonggiRouteItems = gyeonggiRouteJson.response?.msgBody?.busRouteList ?? [];
  const gyeonggiRouteList = Array.isArray(gyeonggiRouteItems) ? gyeonggiRouteItems : [gyeonggiRouteItems].filter(Boolean);
  if (Number(gyeonggiRouteJson.response?.msgHeader?.resultCode) !== 0 || gyeonggiRouteList.length === 0) {
    throw new Error("경기 경유 노선 조회에 실패했습니다.");
  }

  let seoulHttps = "지원 안 됨";
  try {
    const httpsResult = await get("https://ws.bus.go.kr/api/rest/stationinfo/getStationByName", {
      serviceKey,
      stSrch: "서울역",
    });
    seoulHttps = `HTTP ${httpsResult.status}`;
  } catch {
    seoulHttps = "연결 실패";
  }

  console.log("[PASS] 서울 정류장 경유 노선 조회", {
    status: seoulRoutes.status,
    stopName: seoulStop.name,
    routeCount: seoulRouteItems.length,
    sample: {
      routeName: value(seoulRouteItems[0], "rtNm"),
      routeId: value(seoulRouteItems[0], "busRouteId"),
      direction: value(seoulRouteItems[0], "adirection"),
      stopOrder: value(seoulRouteItems[0], "staOrd"),
    },
  });
  console.log("[PASS] 경기 정류장 경유 노선 조회", {
    status: gyeonggiRoutes.status,
    stopName: gyeonggiStop.stationName,
    routeCount: gyeonggiRouteList.length,
    sample: {
      routeName: gyeonggiRouteList[0].routeName,
      routeId: gyeonggiRouteList[0].routeId,
      direction: gyeonggiRouteList[0].routeDestName,
      stopOrder: gyeonggiRouteList[0].staOrder,
    },
  });
  console.log(`[INFO] 서울 HTTPS: ${seoulHttps}`);
  console.log("인증키와 요청 URL은 출력하지 않았습니다.");
}

main().catch((error) => {
  console.error(`[FAIL] ${error instanceof Error ? error.message : String(error)}`);
  process.exitCode = 1;
});
