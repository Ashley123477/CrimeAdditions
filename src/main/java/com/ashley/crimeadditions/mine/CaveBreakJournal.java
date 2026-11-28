package com.ashley.crimeadditions.mine;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.zip.CRC32;

/** Small write-ahead records: force each authorization before allowing the world mutation. */
final class CaveBreakJournal {
    static final int RECORD_BYTES=24;
    private final Path path;
    CaveBreakJournal(Path path){this.path=path;}

    void append(UUID epoch,int index)throws IOException {
        var record=ByteBuffer.allocate(RECORD_BYTES);
        record.putLong(epoch.getMostSignificantBits()).putLong(epoch.getLeastSignificantBits()).putInt(index);
        record.putInt(checksum(record.array()));record.flip();
        try(var channel=FileChannel.open(path,StandardOpenOption.CREATE,StandardOpenOption.WRITE,StandardOpenOption.APPEND)){
            while(record.hasRemaining())channel.write(record);
            channel.force(true);
        }
    }
    int replay(UUID epoch,IntConsumer pending)throws IOException {
        if(!Files.exists(path))return 0;
        // A healthy controller compacts at 1024 records. Bound damaged/unexpected input too.
        long size=Files.size(path);
        if(size%RECORD_BYTES!=0 || size>24_000_000)throw new IOException("Invalid cave break journal length");
        int count=0;
        try(var channel=FileChannel.open(path,StandardOpenOption.READ)){
            var record=ByteBuffer.allocate(RECORD_BYTES);
            while(channel.position()<size){
                record.clear();while(record.hasRemaining())if(channel.read(record)<0)throw new IOException("Truncated cave break record");
                record.flip();var saved=new UUID(record.getLong(),record.getLong());int index=record.getInt();
                if(record.getInt()!=checksum(record.array()))throw new IOException("Cave break record checksum mismatch");
                // A checkpoint committed before compaction makes older records harmless.
                if(saved.equals(epoch)){pending.accept(index);count++;}
            }
        }
        return count;
    }
    void clear()throws IOException {
        if(!Files.exists(path))return;
        try(var channel=FileChannel.open(path,StandardOpenOption.WRITE,StandardOpenOption.TRUNCATE_EXISTING)){channel.force(true);}
    }
    private static int checksum(byte[] record){var crc=new CRC32();crc.update(record,0,20);return (int)crc.getValue();}
}
