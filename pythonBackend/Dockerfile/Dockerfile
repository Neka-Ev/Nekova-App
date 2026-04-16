FROM python:3.11-slim

ARG APT_MIRROR=mirrors.aliyun.com
ARG PIP_INDEX_URL=https://pypi.tuna.tsinghua.edu.cn/simple
ARG PIP_TRUSTED_HOST=pypi.tuna.tsinghua.edu.cn

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PIP_NO_CACHE_DIR=1 \
    PIP_DISABLE_PIP_VERSION_CHECK=1

WORKDIR /app/pythonBackend

RUN pip config set global.index-url ${PIP_INDEX_URL} \
 && pip config set global.trusted-host ${PIP_TRUSTED_HOST}

RUN if [ -f /etc/apt/sources.list.d/debian.sources ]; then \
      sed -i "s@deb.debian.org@${APT_MIRROR}@g; s@security.debian.org@${APT_MIRROR}@g" /etc/apt/sources.list.d/debian.sources; \
    elif [ -f /etc/apt/sources.list ]; then \
      sed -i "s@deb.debian.org@${APT_MIRROR}@g; s@security.debian.org@${APT_MIRROR}@g" /etc/apt/sources.list; \
    fi \
    && apt-get -o Acquire::Retries=5 -o Acquire::ForceIPv4=true update \
    && apt-get install -y --no-install-recommends build-essential curl \
    && rm -rf /var/lib/apt/lists/*

RUN python -m pip install --upgrade pip setuptools wheel \
    && python -m pip install \
        langchain \
        langchain-community \
        langchain-openai \
        langchain-huggingface \
        langchain-chroma \
        langchain-core \
        langchain-text-splitters \
        chromadb \
        sentence-transformers \
        uvicorn \
        fastapi \
        python-multipart \
        pydantic \
        sqlalchemy \
        pymysql \
        requests \
        zhipuai \
        pytest \
        duckduckgo-search \
        ddgs \
        beautifulsoup4 \
        selenium \
        webdriver-manager
COPY . /app/pythonBackend

RUN mkdir -p /app/pythonBackend/data/chromadb

EXPOSE 8000 8001

CMD ["python", "main.py"]
