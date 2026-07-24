const { PrismaClient } = require('./backend/node_modules/@prisma/client');
const prisma = new PrismaClient();

async function check() {
    const today = new Date();
    today.setUTCHours(0,0,0,0);
    const absensi = await prisma.absensi.findMany({
        orderBy: { createdAt: 'desc' },
        take: 5,
        include: { user: true }
    });
    console.log(JSON.stringify(absensi, null, 2));
}

check()
    .catch(console.error)
    .finally(() => prisma.$disconnect());
