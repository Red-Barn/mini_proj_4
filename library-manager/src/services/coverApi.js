import { updateBook } from "./bookApi.js";

const OPENAI_URL = "https://api.openai.com/v1/images/generations";

// 표지를 가로 600px JPEG로 줄여 data URL로 돌려줍니다. (PNG 3~4MB → 약 150KB)
async function compressImage(dataUrl, maxWidth = 600, quality = 0.8) {
  const img = new Image();
  img.src = dataUrl;
  await img.decode();

  const scale = Math.min(1, maxWidth / img.naturalWidth);
  const canvas = document.createElement("canvas");
  canvas.width = Math.round(img.naturalWidth * scale);
  canvas.height = Math.round(img.naturalHeight * scale);
  canvas.getContext("2d").drawImage(img, 0, 0, canvas.width, canvas.height);

  return canvas.toDataURL("image/jpeg", quality);
}

function createCoverPrompt(title, content, customPrompt = "") {
  const extraInstruction = customPrompt.trim()
    ? `\n추가 사용자 요청사항:\n${customPrompt.trim()}\n`
    : "";

  return `
다음 도서의 정보를 분석하여 책의 내용과 분위기에 어울리는 표지 이미지를 생성해주세요.

도서 제목: ${title}
도서 내용: ${content}
${extraInstruction}
다음 사항을 분석하여 이미지에 반영해주세요.
- 작품의 장르와 전체적인 분위기
- 이야기의 배경과 주요 장면
- 등장인물의 감정과 작품의 핵심 메시지
- 작품을 상징적으로 표현할 수 있는 시각적 요소

이미지 생성 요구사항:
1. 책의 내용과 감정을 시각적으로 표현해주세요.
2. 작품의 특징이 드러나도록 색상, 구도, 분위기를 구성해주세요.
3. 독자의 관심을 끌 수 있는 창의적이고 완성도 높은 표지를 제작해주세요.
4. 세로형 책 표지 비율로 제작해주세요.
5. 실제 출판물에 사용할 수 있을 정도의 높은 디자인 품질을 유지해주세요.
6. 이미지에는 제목, 글자, 문자 등의 텍스트를 포함하지 마세요.
`;
}

export async function generateCover(
  title,
  content,
  apiKey,
  { quality = "medium", customPrompt = "" } = {}
) {
  if (!apiKey?.trim()) {
    throw new Error("OpenAI API 키를 입력해주세요.");
  }
  if (!title?.trim() || !content?.trim()) {
    throw new Error("제목과 내용을 입력해주세요.");
  }

  const prompt = createCoverPrompt(title, content, customPrompt);

  let response;
  try {
    response = await fetch(OPENAI_URL, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${apiKey.trim()}`
      },
      body: JSON.stringify({
        model: "gpt-image-2",
        prompt: prompt,
        n: 3,
        size: "1024x1536",
        quality: quality,
        output_format: "png"
      })
    });
  } catch {
    throw new Error("OpenAI 서버에 연결할 수 없습니다. 네트워크 상태를 확인해 주세요.");
  }

  // 오류 응답이 JSON이 아닐 수도 있으므로 파싱 실패를 허용
  const data = await response.json().catch(() => null);

  if (!response.ok) {
    throw new Error(data?.error?.message || `OpenAI 이미지 생성에 실패했습니다. (${response.status})`);
  }

  const images = (data?.data ?? [])
    .filter((image) => image.b64_json)
    .map((image) => `data:image/png;base64,${image.b64_json}`);

  if (images.length === 0) {
    throw new Error("생성된 이미지를 받지 못했습니다.");
  }

  return Promise.all(images.map((image) => compressImage(image)));
}
export function saveCover(bookId, imageUrl) {
  return updateBook(bookId, { coverImageUrl: imageUrl });
}