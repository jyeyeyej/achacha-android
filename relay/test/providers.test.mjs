import test from "node:test";
import assert from "node:assert/strict";
import { createProviders } from "../src/providers.mjs";

test("Seoul stop response maps provider IDs without losing direction", async () => {
  const xml = `<ServiceResult><msgHeader><headerCd>0</headerCd></msgHeader><msgBody><itemList><stId>101</stId><arsId>02003</arsId><stNm>서울역</stNm><nxtStn>숭례문</nxtStn></itemList></msgBody></ServiceResult>`;
  const api = createProviders("secret", async () => ({ ok: true, text: async () => xml }));
  const result = await api.searchStops("SEOUL", "서울역");
  assert.deepEqual(result[0], { provider: "SEOUL", id: "101", publicNumber: "02003", name: "서울역", direction: "숭례문", latitude: null, longitude: null });
});

test("Gyeonggi arrivals keep both vehicle IDs and seconds", async () => {
  const body = JSON.stringify({ response: { msgHeader: { resultCode: 0, queryTime: "2026-11-25 10:00:00.0" }, msgBody: { busArrivalItem: { predictTimeSec1: 90, predictTimeSec2: 600, vehId1: 11, vehId2: 22, locationNo1: 1, locationNo2: 5 } } } });
  const api = createProviders("secret", async () => ({ ok: true, text: async () => body }));
  const result = await api.arrivals("GYEONGGI", "200", "300", 4);
  assert.equal(result.first.vehicleId, "11");
  assert.equal(result.second.vehicleId, "22");
  assert.equal(result.first.etaSeconds, 90);
  assert.equal(result.second.etaSeconds, 600);
  assert.equal(result.status, "AVAILABLE");
});
