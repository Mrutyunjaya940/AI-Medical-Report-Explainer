import { mock, paths } from "../api/endpoints";
import { request } from "../api/axiosClient";
export async function feedback(
  id: string,
  explanationId: string,
  comment: string,
) {
  if (!mock)
    await request(paths.feedback(id), "post", {
      explanationId,
      comment,
      category: "OTHER",
    });
}
